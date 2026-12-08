package com.thinkkit.sysModule.sysAi.application;

import com.thinkkit.sysModule.sysAi.application.tools.AggregateMatch;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQuery;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryRequest;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryResult;
import com.thinkkit.sysModule.sysAi.application.tools.QueryValidationException;
import com.thinkkit.sysModule.sysAi.application.tools.descriptors.LoginHistoryAggregate;
import com.thinkkit.sysModule.sysAi.application.tools.descriptors.MenuAggregate;
import com.thinkkit.sysModule.sysAi.application.tools.descriptors.NoticeAggregate;
import com.thinkkit.sysModule.sysAi.application.tools.descriptors.OnlineUserAggregate;
import com.thinkkit.sysModule.sysAi.application.tools.descriptors.OperationLogAggregate;
import com.thinkkit.sysModule.sysAi.application.tools.descriptors.RoleAggregate;
import com.thinkkit.sysModule.sysAi.application.tools.descriptors.UserAggregate;
import com.thinkkit.sysModule.sysAi.config.AiProperties;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.ToolVo;
import com.thinkkit.sysModule.sysMenu.infrastructure.mapper.MenuMapper;
import com.thinkkit.sysModule.sysNotice.infrastructure.mapper.NoticeMapper;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.OperationLogMapper;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.UserLoginHistoryMapper;
import com.thinkkit.sysModule.sysRole.infrastructure.mapper.RoleMapper;
import com.thinkkit.sysModule.sysUser.infrastructure.mapper.UserMapper;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonArraySchema;
import dev.langchain4j.model.chat.request.json.JsonBooleanSchema;
import dev.langchain4j.model.chat.request.json.JsonIntegerSchema;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.model.chat.request.json.JsonStringSchema;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo;

/**
 * 聚合查询工具注册表（显式构造，不使用反射扫描）。
 * <p>渐进发现：上下文里只常驻 search_tools 与 query_aggregate 两个轻量工具，
 * 聚合清单与字段说明按需检索后进入上下文。</p>
 */
@Component
public class AiToolRegistry {

    /** 检索工具名 */
    public static final String SEARCH_TOOL_NAME = "search_tools";

    /** 执行工具名（单入口 + aggregate 判别参数） */
    public static final String QUERY_TOOL_NAME = "query_aggregate";

    /** 单次检索最多返回的聚合数 */
    private static final int SEARCH_LIMIT = 5;

    /** 业务同义词 */
    private static final Map<String, List<String>> SYNONYMS = Map.of(
            "notice", List.of("公告", "通知", "消息", "置顶"),
            "user", List.of("用户", "账号", "会员", "人员", "管理员", "手机号", "邮箱"),
            "login_history", List.of("登录", "登出", "登录记录", "ip", "设备", "浏览器"),
            "online_user", List.of("在线", "在线用户", "当前在线"),
            "operation_log", List.of("操作日志", "审计", "操作记录", "接口", "调用"),
            "role", List.of("角色", "权限组"),
            "menu", List.of("菜单", "权限码", "路由", "按钮权限"));

    private final AiProperties properties;
    private final List<AggregateQuery> queries;

    public AiToolRegistry(AiProperties properties,
                          NoticeMapper noticeMapper,
                          UserMapper userMapper,
                          UserLoginHistoryMapper loginHistoryMapper,
                          OperationLogMapper operationLogMapper,
                          RoleMapper roleMapper,
                          MenuMapper menuMapper) {
        this.properties = properties;
        this.queries = List.of(
                new NoticeAggregate(noticeMapper),
                new UserAggregate(userMapper),
                new LoginHistoryAggregate(loginHistoryMapper),
                new OnlineUserAggregate(loginHistoryMapper),
                new OperationLogAggregate(operationLogMapper),
                new RoleAggregate(roleMapper),
                new MenuAggregate(menuMapper));
    }

    /** 聚合名清单（报错提示用） */
    public String catalog() {
        return String.join("、", queries.stream().map(AggregateQuery::name).toList());
    }

    /** 工具清单（供 AI 运维页展示） */
    public List<AiChatVo.ToolVo> describe() {
        return queries.stream()
                .map(query -> new AiChatVo.ToolVo(query.name(), gloss(query), query.description()))
                .toList();
    }

    /** 构造常驻工具：search_tools（检索）+ query_aggregate（执行） */
    public List<ToolSpecification> buildTools() {
        var search = ToolSpecification.builder()
                .name(SEARCH_TOOL_NAME)
                .description("按关键词检索可查询的数据聚合。覆盖通知、用户、权限、审计等；"
                             + "返回命中的聚合名、说明以及该聚合的可用字段与过滤条件。不确定用哪个聚合时先调用本工具，再用 query_aggregate 查询。")
                .parameters(JsonObjectSchema.builder()
                        .addProperty("query", JsonStringSchema.builder().description("检索关键词").build())
                        .required("query")
                        .build())
                .build();

        var requestSchema = JsonObjectSchema.builder()
                .addProperty("scope", JsonStringSchema.builder().description("current/all/asOf，默认 current").build())
                .addProperty("asOf", JsonStringSchema.builder().description("ISO 时间，scope=asOf 时必填").build())
                .addProperty("filters", JsonObjectSchema.builder()
                        .description("字段→值；文本精确匹配，~ 前缀表示包含；日期用 字段From / 字段To")
                        .additionalProperties(true)
                        .build())
                .addProperty("fields", JsonArraySchema.builder()
                        .description("返回字段")
                        .items(JsonStringSchema.builder().build())
                        .build())
                .addProperty("orderBy", JsonStringSchema.builder().description("排序字段，- 前缀倒序").build())
                .addProperty("limit", JsonIntegerSchema.builder().description("每页行数").build())
                .addProperty("offset", JsonIntegerSchema.builder().description("分页起点，默认 0").build())
                .addProperty("distinct", JsonBooleanSchema.builder().description("按返回字段去重").build())
                .addProperty("groupBy", JsonStringSchema.builder().description("分组字段").build())
                .addProperty("metrics", JsonArraySchema.builder()
                        .description("count 或 sum:字段")
                        .items(JsonStringSchema.builder().build())
                        .build())
                .additionalProperties(false)
                .build();

        var query = ToolSpecification.builder()
                .name(QUERY_TOOL_NAME)
                .description("""
                        按聚合查询数据（只读，可查 SCD2 历史版本）。
                        aggregate 必须取自 search_tools 的返回结果。
                        参数：scope=current（当前版本，默认）/ all（全部历史版本，不含已删除）/ asOf（指定时间点的历史版本，不含已删除）；asOf=ISO 时间（asOf 时必填）；filters=字段→值；fields=返回字段；orderBy=字段（- 前缀倒序）；limit=每页行数；offset=分页起点（默认 0，配合 hasMore 翻页）；distinct=按返回字段去重；groupBy=分组字段；metrics=count 或 sum:字段。
                        filters 规则：文本精确匹配，值以 ~ 开头为包含；日期用 字段From / 字段To；枚举、布尔按名称传值（如 MENU、true）。
                        返回里 total=命中总数、count=本次行数、hasMore=是否还有更多（可用 offset 继续取）、scanCapped=是否触达扫描上限。
                        scope=all / asOf 必须同时提供 filters，否则报错；行数上限会被截断。
                        scope=all / asOf 返回的版本不含已逻辑删除的记录。
                        字段名传错时，报错会列出该聚合的可用字段。""")
                .parameters(JsonObjectSchema.builder()
                        .addProperty("aggregate", JsonStringSchema.builder()
                                .description("聚合名，取自 search_tools 的返回结果")
                                .build())
                        .addProperty("request", requestSchema)
                        .required("aggregate", "request")
                        .build())
                .build();

        return List.of(search, query);
    }

    /** 工具面审计：AI 能力必须保持「只读 + 固定两个工具」 */
    public static void verify(List<ToolSpecification> tools) {
        var names = tools.stream().map(ToolSpecification::name).toList();
        var expected = names.size() == 2
                       && SEARCH_TOOL_NAME.equalsIgnoreCase(names.get(0))
                       && QUERY_TOOL_NAME.equalsIgnoreCase(names.get(1));

        if (!expected) {
            throw new IllegalStateException(
                    "AI 工具面审计失败：应恰好注册 " + SEARCH_TOOL_NAME + "、" + QUERY_TOOL_NAME
                    + " 两个只读工具，实际为 " + String.join("、", names) + "。新增能力前请先修订隔离方案。");
        }
    }

    /** 按关键词检索聚合（关键词 + 二元组 + 业务同义词打分） */
    public List<AggregateMatch> search(String rawQuery, int limit) {
        var effectiveLimit = Math.max(1, limit);
        var text = rawQuery == null ? "" : rawQuery.trim();

        if (text.isEmpty()) {
            return queries.stream().limit(effectiveLimit).map(this::toSummary).toList();
        }

        var terms = extractTerms(text);

        var scored = new ArrayList<Map.Entry<AggregateQuery, Integer>>();
        for (var query : queries) {
            scored.add(Map.entry(query, score(query, terms)));
        }
        scored.sort(Comparator.<Map.Entry<AggregateQuery, Integer>>comparingInt(Map.Entry::getValue)
                .reversed()
                .thenComparing(entry -> entry.getKey().name()));

        // 一个都没命中：给出全部聚合的简明清单
        if (scored.get(0).getValue() <= 0) {
            return scored.stream().map(entry -> toSummary(entry.getKey())).toList();
        }

        return scored.stream()
                .filter(entry -> entry.getValue() > 0)
                .limit(effectiveLimit)
                .map(entry -> new AggregateMatch(entry.getKey().name(), gloss(entry.getKey()), entry.getKey().description()))
                .toList();
    }

    /** 执行聚合查询 */
    public AggregateQueryResult execute(String aggregate, AggregateQueryRequest request) {
        var query = find(aggregate);
        if (query == null) {
            throw new QueryValidationException("UNKNOWN_AGGREGATE", "未知聚合：" + aggregate, "可用：" + catalog());
        }
        var maxRows = properties.getMaxRows() == null ? 50 : properties.getMaxRows();
        return query.query(request == null ? new AggregateQueryRequest() : request, maxRows);
    }

    /** 按聚合名查找（兼容带 query_ 前缀与历史工具名） */
    public AggregateQuery find(String name) {
        if (name == null) {
            return null;
        }
        return queries.stream()
                .filter(query -> query.name().equalsIgnoreCase(name)
                                 || ("query_" + query.name()).equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public List<AggregateQuery> queries() {
        return queries;
    }

    // ==================== 检索实现 ====================

    private AggregateMatch toSummary(AggregateQuery query) {
        return new AggregateMatch(query.name(), gloss(query), null);
    }

    private static List<String> extractTerms(String query) {
        var terms = new LinkedHashSet<String>();
        var normalized = query.replaceAll("[\\s\\t,，、。?？]+", " ");
        for (var segment : normalized.split(" ")) {
            var term = segment.trim();
            if (term.isEmpty()) {
                continue;
            }
            for (var particle : new String[]{"的", "是", "有", "在", "和", "与"}) {
                term = term.replace(particle, " ");
            }
            for (var piece : term.split(" ")) {
                if (piece.isBlank()) {
                    continue;
                }
                terms.add(piece);
                // 中文无空格：补充二元组，让“有多少个用户”能命中“用户”
                for (var i = 0; i + 2 <= piece.length(); i++) {
                    terms.add(piece.substring(i, i + 2));
                }
            }
        }
        return new ArrayList<>(terms);
    }

    private static int score(AggregateQuery query, List<String> terms) {
        var name = query.name();
        var gloss = gloss(query);
        var description = query.description();
        var synonyms = SYNONYMS.getOrDefault(name, List.of());
        var score = 0;

        for (var term : terms) {
            if (name.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT))) {
                score += 4;
            } else if (synonyms.stream().anyMatch(word -> word.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT))
                                                          || term.toLowerCase(Locale.ROOT).contains(word.toLowerCase(Locale.ROOT)))) {
                score += 5;
            } else if (gloss.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT))) {
                score += 3;
            } else if (description.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT))) {
                score += 1;
            }
        }

        return score;
    }

    /** 从聚合说明的首句提取中文短语（检索摘要） */
    private static String gloss(AggregateQuery query) {
        var text = query.description();

        var stop = text.indexOf('。');
        if (stop > 0) {
            text = text.substring(0, stop);
        }

        var paren = text.indexOf('（');
        if (paren > 0) {
            text = text.substring(0, paren);
        }

        if (text.startsWith("查询")) {
            text = text.substring(2);
        }

        return text.length() <= 12 ? text : text.substring(0, 12);
    }
}