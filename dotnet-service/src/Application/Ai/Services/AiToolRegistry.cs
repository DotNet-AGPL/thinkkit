using Application.Ai.Options;
using Application.Ai.Tools;
using Application.Ai.Vo;
using Application.Ai.Tools.Descriptors;
using Domain.Audit.Aggregates.OperationLogAggregate;
using Domain.Identity.Aggregates.MenuAggregate;
using Domain.Identity.Aggregates.RoleAggregate;
using Domain.Identity.Aggregates.UserAggregate;
using Domain.Notice.Aggregates.NoticeAggregate;
using Microsoft.Extensions.AI;
using Microsoft.Extensions.Options;

namespace Application.Ai.Services;

/// <summary>
/// 聚合查询工具注册表（显式构造，不使用反射扫描）。
/// <para>采用渐进发现（progressive discovery）：上下文里只常驻 <c>search_tools</c> 与 <c>query_aggregate</c>
/// 两个轻量工具，聚合清单与字段说明按需检索后进入上下文；
/// 对应 MCP 客户端最佳实践的三层（catalog → inspect → execute）与 Anthropic/OpenAI 的 tool search。</para>
/// </summary>
[Scoped]
public class AiToolRegistry
{
    /// <summary>检索工具名</summary>
    public const string SearchToolName = "search_tools";

    /// <summary>执行工具名（单入口 + aggregate 判别参数，避免每个聚合重复一份 schema）</summary>
    public const string QueryToolName = "query_aggregate";

    /// <summary>单次检索最多返回的聚合数</summary>
    private const int SearchLimit = 5;

    /// <summary>业务同义词（聚合名 → 额外检索词），新增聚合时在此补充即可</summary>
    private static readonly Dictionary<string, string[]> Synonyms = new(StringComparer.OrdinalIgnoreCase)
    {
        ["notice"] = ["公告", "通知", "消息", "置顶"],
        ["user"] = ["用户", "账号", "会员", "人员", "管理员", "手机号", "邮箱"],
        ["login_history"] = ["登录", "登出", "登录记录", "ip", "设备", "浏览器"],
        ["online_user"] = ["在线", "在线用户", "当前在线"],
        ["operation_log"] = ["操作日志", "审计", "操作记录", "接口", "调用"],
        ["role"] = ["角色", "权限组"],
        ["menu"] = ["菜单", "权限码", "路由", "按钮权限"]
    };

    private readonly AiOptions _options;

    /// <summary>构造函数</summary>
    public AiToolRegistry(
        INoticeRepository noticeRepository,
        IUserRepository userRepository,
        IUserLoginHistoryRepository loginHistoryRepository,
        IOperationLogRepository operationLogRepository,
        IRoleRepository roleRepository,
        IMenuRepository menuRepository,
        IOptions<AiOptions> options)
    {
        _options = options.Value;

        Queries =
        [
            new NoticeQuery(noticeRepository),
            new UserQuery(userRepository),
            new LoginHistoryQuery(loginHistoryRepository),
            new OnlineUserQuery(loginHistoryRepository),
            new OperationLogQuery(operationLogRepository),
            new RoleQuery(roleRepository),
            new MenuQuery(menuRepository)
        ];
    }

    /// <summary>已注册的聚合查询</summary>
    public IReadOnlyList<IAggregateQuery> Queries { get; }

    /// <summary>聚合名清单（报错提示用）</summary>
    public string Catalog => string.Join("、", Queries.Select(query => query.Name));

    /// <summary>工具清单（供 AI 运维页展示：聚合名 + 中文摘要 + 字段说明）</summary>
    public List<AiChatVo.ToolVo> Describe()
        => Queries
            .Select(query => new AiChatVo.ToolVo
            {
                Name = query.Name,
                Summary = Gloss(query),
                Description = query.Description
            })
            .ToList();

    /// <summary>构造常驻工具：search_tools（检索）+ query_aggregate（执行）</summary>
    public IList<AITool> BuildTools()
    {
        var maxRows = _options.MaxRows;

        return
        [
            AIFunctionFactory.Create(
                (string query) => Search(query, SearchLimit),
                SearchToolName,
                "按关键词检索可查询的数据聚合。覆盖通知、用户、权限、审计等；" +
                "返回命中的聚合名、说明以及该聚合的可用字段与过滤条件。不确定用哪个聚合时先调用本工具，再用 query_aggregate 查询。"),

            AIFunctionFactory.Create(
                (string aggregate, AggregateQueryRequest request) => ExecuteAsync(aggregate, request, maxRows),
                QueryToolName,
                "按聚合查询数据（只读，可查 SCD2 历史版本）。\n" +
                "aggregate 必须取自 search_tools 的返回结果。\n" +
                "参数：scope=current/all/asOf（默认 current）；asOf=ISO 时间（asOf 时必填）；filters=字段→值；" +
                "fields=返回字段；orderBy=字段（- 前缀倒序）；limit=每页行数；offset=分页起点（默认 0，配合 hasMore 翻页）；" +
                "distinct=按返回字段去重；groupBy=分组字段；metrics=count 或 sum:字段。\n" +
                "filters 规则：文本精确匹配，值以 ~ 开头为包含；日期用 字段From / 字段To；枚举、布尔按名称传值（如 MENU、true）。\n" +
                "返回里 total=命中总数、count=本次行数、hasMore=是否还有更多（可用 offset 继续取）、scanCapped=是否触达扫描上限。\n" +
                "scope=all / asOf 必须同时提供 filters，否则报错；行数上限会被截断。\n" +
                "字段名传错时，报错会列出该聚合的可用字段。")
        ];
    }

    /// <summary>
    /// 工具面审计：AI 能力必须保持"只读 + 固定两个工具"。
    /// <para>新增写操作、代码执行、文件导出、外部 HTTP 等能力时本审计会失败——这是刻意设计：
    /// 那属于安全边界变更，必须重新评估隔离档位（见 .agents/rules/ai-tool-surface.md）。</para>
    /// </summary>
    public static void Verify(IEnumerable<AITool> tools)
    {
        var names = tools.OfType<AIFunction>().Select(tool => tool.Name).ToArray();

        var expected = names.Length == 2
                       && string.Equals(names[0], SearchToolName, StringComparison.OrdinalIgnoreCase)
                       && string.Equals(names[1], QueryToolName, StringComparison.OrdinalIgnoreCase);

        if (!expected)
            throw new InvalidOperationException(
                $"AI 工具面审计失败：应恰好注册 {SearchToolName}、{QueryToolName} 两个只读工具，" +
                $"实际为 {string.Join("、", names)}。新增能力前请先修订隔离方案。");
    }

    /// <summary>按关键词检索聚合（关键词 + 二元组 + 业务同义词打分）</summary>
    public IReadOnlyList<AggregateMatch> Search(string? query, int limit = SearchLimit)
    {
        var text = query?.Trim();
        if (string.IsNullOrEmpty(text))
            return Queries.Take(Math.Max(1, limit)).Select(ToSummary).ToList();

        var terms = ExtractTerms(text);

        var scored = Queries
            .Select(item => new
            {
                Query = item,
                Score = Score(item, terms)
            })
            .OrderByDescending(x => x.Score)
            .ThenBy(x => x.Query.Name, StringComparer.Ordinal)
            .ToList();

        // 一个都没命中：给出全部聚合的简明清单，让模型自己挑（不返回冗长的字段说明）
        if (scored[0].Score <= 0)
            return scored.Select(x => ToSummary(x.Query)).ToList();

        return scored
            .Where(x => x.Score > 0)
            .Take(Math.Max(1, limit))
            .Select(x => new AggregateMatch
            {
                Aggregate = x.Query.Name,
                Summary = Gloss(x.Query),
                Detail = x.Query.Description
            })
            .ToList();
    }

    /// <summary>执行聚合查询（工具委托；实际调用由 AiChatAppService 直接分发）</summary>
    public Task<AggregateQueryResult> ExecuteAsync(string aggregate, AggregateQueryRequest? request, int maxRows)
    {
        var query = Find(aggregate)
            ?? throw new QueryValidationException("UNKNOWN_AGGREGATE", $"未知聚合：{aggregate}", $"可用：{Catalog}");

        return query.QueryAsync(request ?? new AggregateQueryRequest(), maxRows);
    }

    /// <summary>按聚合名查找（兼容带 query_ 前缀与历史工具名）</summary>
    public IAggregateQuery? Find(string name)
        => Queries.FirstOrDefault(query =>
            string.Equals(query.Name, name, StringComparison.OrdinalIgnoreCase) ||
            string.Equals($"query_{query.Name}", name, StringComparison.OrdinalIgnoreCase));

    // ==================== 检索实现 ====================

    private static AggregateMatch ToSummary(IAggregateQuery query)
        => new() { Aggregate = query.Name, Summary = Gloss(query) };

    private static IEnumerable<string> ExtractTerms(string query)
    {
        var terms = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        var separators = new[] { ' ', '\t', ',', '，', '、', '。', '?', '？', '的', '是', '有', '在', '和', '与' };

        foreach (var segment in query.Split(separators, StringSplitOptions.RemoveEmptyEntries))
        {
            var term = segment.Trim();
            if (term.Length == 0)
                continue;

            terms.Add(term);

            // 中文无空格：补充二元组，让“有多少个用户”能命中“用户”
            for (var i = 0; i + 2 <= term.Length; i++)
                terms.Add(term.Substring(i, 2));
        }

        return terms;
    }

    private static int Score(IAggregateQuery query, IEnumerable<string> terms)
    {
        var name = query.Name;
        var gloss = Gloss(query);
        var description = query.Description;
        var synonyms = Synonyms.TryGetValue(name, out var words) ? words : [];
        var score = 0;

        foreach (var term in terms)
        {
            if (name.Contains(term, StringComparison.OrdinalIgnoreCase))
                score += 4;
            else if (synonyms.Any(word => word.Contains(term, StringComparison.OrdinalIgnoreCase)
                                          || term.Contains(word, StringComparison.OrdinalIgnoreCase)))
                score += 5;
            else if (gloss.Contains(term, StringComparison.OrdinalIgnoreCase))
                score += 3;
            else if (description.Contains(term, StringComparison.OrdinalIgnoreCase))
                score += 1;
        }

        return score;
    }

    /// <summary>从聚合说明的首句提取中文短语（检索摘要）</summary>
    private static string Gloss(IAggregateQuery query)
    {
        var text = query.Description;

        var stop = text.IndexOf('。');
        if (stop > 0)
            text = text[..stop];

        var paren = text.IndexOf('（');
        if (paren > 0)
            text = text[..paren];

        if (text.StartsWith("查询", StringComparison.Ordinal))
            text = text[2..];

        return text.Length <= 12 ? text : text[..12];
    }
}
