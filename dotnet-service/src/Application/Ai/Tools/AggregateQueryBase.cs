using System.Linq.Expressions;
using System.Reflection;
using Domain.Common;
using Microsoft.EntityFrameworkCore;

namespace Application.Ai.Tools;

/// <summary>聚合查询结果</summary>
public sealed class AggregateQueryResult
{
    /// <summary>聚合名称</summary>
    public string Aggregate { get; init; } = string.Empty;

    /// <summary>数据范围</summary>
    public string Scope { get; init; } = "current";

    /// <summary>分组字段（未分组为 null）</summary>
    public string? GroupBy { get; init; }

    /// <summary>行数（本次返回的行数；分组时为组数）</summary>
    public int Count { get; init; }

    /// <summary>命中总数（未分页前的全量；分组时为组总数）</summary>
    public int Total { get; init; }

    /// <summary>分页起点</summary>
    public int Offset { get; init; }

    /// <summary>是否还有更多数据（Offset + Count &lt; Total）</summary>
    public bool HasMore { get; init; }

    /// <summary>是否触达单次扫描上限（此时 Total 可能不是全量）</summary>
    public bool ScanCapped { get; init; }

    /// <summary>该聚合在当前范围下的总条数（仅当本次命中 0 条时返回，用于区分"库中没有"与"条件太严"）</summary>
    public int? AggregateTotal { get; init; }

    /// <summary>给模型的补充提示（如空结果解释）</summary>
    public string? Hint { get; init; }

    /// <summary>聚合语义说明（每次结果都带，避免模型误读，如「在线用户按会话计数」）</summary>
    public string? Note { get; init; }

    /// <summary>返回字段（未分组时）</summary>
    public string[]? Fields { get; init; }

    /// <summary>数据行</summary>
    public List<Dictionary<string, object?>> Rows { get; init; } = new();
}

/// <summary>聚合查询接口</summary>
public interface IAggregateQuery
{
    /// <summary>聚合名称</summary>
    string Name { get; }

    /// <summary>工具说明</summary>
    string Description { get; }

    /// <summary>执行查询</summary>
    Task<AggregateQueryResult> QueryAsync(AggregateQueryRequest request, int maxRows, CancellationToken cancellationToken = default);
}

/// <summary>聚合查询基类：统一的 scope / 过滤 / 投影 / 分组</summary>
public abstract class AggregateQueryBase<T> : IAggregateQuery where T : IBaseEntity
{
    /// <summary>单次查询最多载入的行数（防止无过滤全表扫描）</summary>
    private const int MaxScanRows = 5000;

    /// <summary>聚合名称（工具名后缀）</summary>
    public abstract string Name { get; }

    /// <summary>工具说明（给模型看）</summary>
    public abstract string Description { get; }

    /// <summary>数据源（已带数据权限过滤）</summary>
    protected abstract IQueryable<T> Source();

    /// <summary>可投影字段</summary>
    protected abstract IReadOnlyDictionary<string, Func<T, object?>> Projectors { get; }

    /// <summary>可过滤文本字段（服务端翻译）</summary>
    protected abstract IReadOnlyDictionary<string, Expression<Func<T, string?>>> TextFilters { get; }

    /// <summary>可过滤日期字段（配合 From / To 后缀）</summary>
    protected abstract IReadOnlyDictionary<string, Expression<Func<T, DateTime?>>> DateFilters { get; }
    /// <summary>可聚合指标（内存计算，如时长）</summary>
    protected virtual IReadOnlyDictionary<string, Func<T, double>> MetricFields => new Dictionary<string, Func<T, double>>(StringComparer.OrdinalIgnoreCase);

    /// <summary>
    /// <c>string.Contains(string)</c> 的方法引用：从表达式树取，避免按名反射
    /// （<c>Type.GetMethod(nameof(...))</c> 会被 trim 剪掉且属于 AOT 禁忌）。
    /// </summary>
    private static readonly MethodInfo StringContainsMethod =
        ((MethodCallExpression)((Expression<Func<string, string, bool>>)((text, value) => text.Contains(value))).Body).Method;

    /// <summary>可过滤数字字段</summary>
    protected abstract IReadOnlyDictionary<string, Expression<Func<T, int?>>> NumberFilters { get; }

    /// <summary>枚举 / 布尔字段过滤</summary>
    protected virtual IReadOnlyDictionary<string, IFieldFilter<T>> FieldFilters { get; } =
        new Dictionary<string, IFieldFilter<T>>(StringComparer.OrdinalIgnoreCase);

    /// <summary>默认返回字段</summary>
    protected abstract string[] DefaultFields { get; }

    /// <summary>聚合语义说明（每次结果都随附，用于纠正容易被误读的统计口径）</summary>
    protected virtual string? Note => null;

    /// <summary>执查询</summary>
    public async Task<AggregateQueryResult> QueryAsync(AggregateQueryRequest request, int maxRows, CancellationToken cancellationToken = default)
    {
        var scope = ParseScope(request.Scope);
        var filters = request.Filters ?? new Dictionary<string, string>();

        if (scope != QueryScope.Current && filters.Count == 0)
            throw new QueryValidationException(
                "NEEDS_FILTERS",
                "查历史（all/asOf）必须至少带一个过滤条件，避免全表扫描",
                "例如 filters={\"code\":\"XXX\"} 或 日期字段From/To");

        var baseQuery = ApplyScope(Source(), scope, request.AsOf);
        var query = ApplyFilters(baseQuery, filters);

        var offset = Math.Max(0, request.Offset ?? 0);
        var limit = Math.Clamp(request.Limit ?? maxRows, 1, maxRows);

        // 分组聚合
        if (!string.IsNullOrWhiteSpace(request.GroupBy) || request.Metrics is { Length: > 0 })
            return await GroupAsync(baseQuery, query, request, offset, limit, cancellationToken);

        var fields = ResolveFields(request.Fields);
        var scanned = await query.Take(MaxScanRows).ToListAsync(cancellationToken);
        var scanCapped = scanned.Count >= MaxScanRows;

        // 去重针对“返回字段”；排序仍走内存（投影是委托，无法下推到 SQL）
        var candidates = request.Distinct == true
            ? (IEnumerable<T>)scanned.DistinctBy(row => ProjectKey(row, fields))
            : scanned;

        var ordered = OrderRows(candidates, request.OrderBy).ToList();
        var page = ordered.Skip(offset).Take(limit).ToList();

        // 未去重时用 CountAsync 拿准确总数（下推到 SQL，不受扫描上限影响）；
        // 去重后只能统计扫描范围内的行，因此用 ScanCapped 提示“总数可能是下界”
        var total = request.Distinct == true
            ? ordered.Count
            : await query.CountAsync(cancellationToken);

        total = Math.Max(total, offset + page.Count);

        // 空结果要能区分「库中没有」与「条件太严」：额外给出该聚合的总条数
        int? aggregateTotal = null;
        string? hint = null;
        if (total == 0)
        {
            aggregateTotal = await baseQuery.CountAsync(cancellationToken);
            hint = aggregateTotal > 0
                ? $"当前过滤条件命中 0 条；该聚合在 {scope.ToString().ToLowerInvariant()} 范围内共 {aggregateTotal} 条。请勿反复调整条件试探，确认后再作答或放宽条件。"
                : "该聚合没有任何数据，换聚合或直接作答。";
        }

        return new AggregateQueryResult
        {
            Aggregate = Name,
            Scope = scope.ToString().ToLowerInvariant(),
            Fields = fields,
            Count = page.Count,
            Total = total,
            Offset = offset,
            HasMore = offset + page.Count < total,
            ScanCapped = scanCapped,
            AggregateTotal = aggregateTotal,
            Hint = hint,
            Note = Note,
            Rows = page.Select(row => Project(row, fields)).ToList()
        };
    }

    // ==================== 内部实现 ====================

    private enum QueryScope { Current, All, AsOf }

    private static QueryScope ParseScope(string? value) => value?.Trim().ToLowerInvariant() switch
    {
        null or "" or "current" => QueryScope.Current,
        "all" => QueryScope.All,
        "asof" => QueryScope.AsOf,
        _ => throw new QueryValidationException("INVALID_SCOPE", "scope 只能是 current / all / asOf")
    };

    private static IQueryable<T> ApplyScope(IQueryable<T> query, QueryScope scope, DateTime? asOf)
    {
        switch (scope)
        {
            case QueryScope.Current:
                return query.Current();

            case QueryScope.All:
                return query;

            default:
                if (asOf is null)
                    throw new QueryValidationException("MISSING_AS_OF", "scope=asOf 时必须提供 asOf 时间", "格式：2026-01-01T00:00:00");
                // 时间点快照：必须看历史版本区间，不能用 Current()（它只取当前版本）
                var at = asOf.Value;
                return query.Where(x => x.ValidFrom <= at && (x.ValidTo == null || x.ValidTo > at));
        }
    }

    private IQueryable<T> ApplyFilters(IQueryable<T> query, Dictionary<string, string> filters)
    {
        foreach (var (rawKey, rawValue) in filters)
        {
            var key = rawKey.Trim();
            var value = rawValue?.Trim() ?? string.Empty;

            // 日期区间：字段名 + From / To
            if (TryApplyDateRange(ref query, key, value))
                continue;

            if (TextFilters.TryGetValue(key, out var textExpr))
            {
                query = ApplyTextFilter(query, textExpr, value);
                continue;
            }

            if (NumberFilters.TryGetValue(key, out var numberExpr))
            {
                if (!int.TryParse(value, out var number))
                    throw new QueryValidationException("INVALID_NUMBER", $"字段 {key} 需要整数", $"当前值：{value}");
                query = query.Where(BuildEquals(numberExpr, number));
                continue;
            }

            if (FieldFilters.TryGetValue(key, out var fieldFilter))
            {
                query = fieldFilter.Apply(query, value);
                continue;
            }

            throw new QueryValidationException("UNKNOWN_FILTER", $"未知的过滤字段：{key}", $"可用：{FilterHelp()}");
        }

        return query;
    }

    /// <summary>可用过滤字段清单（模型传错字段时回显，避免把清单写死进工具描述）</summary>
    private string FilterHelp()
    {
        var keys = TextFilters.Keys
            .Concat(NumberFilters.Keys)
            .Concat(FieldFilters.Keys)
            .Concat(DateFilters.Keys)
            .Distinct(StringComparer.OrdinalIgnoreCase)
            .OrderBy(x => x, StringComparer.Ordinal);

        return string.Join("、", keys) + "（日期字段可加 From / To 后缀）";
    }

    private bool TryApplyDateRange(ref IQueryable<T> query, string key, string value)
    {
        foreach (var suffix in new[] { "From", "To" })
        {
            if (!key.EndsWith(suffix, StringComparison.OrdinalIgnoreCase))
                continue;

            var fieldName = key[..^suffix.Length];
            if (!DateFilters.TryGetValue(fieldName, out var dateExpr))
                continue;

            if (!DateTime.TryParse(value, out var date))
                throw new QueryValidationException("INVALID_DATE", $"字段 {fieldName} 需要日期时间", $"当前值：{value}");

            query = suffix == "From"
                ? query.Where(BuildGreaterOrEqual(dateExpr, date))
                : query.Where(BuildLessOrEqual(dateExpr, date));
            return true;
        }

        return false;
    }

    private async Task<AggregateQueryResult> GroupAsync(
        IQueryable<T> baseQuery,
        IQueryable<T> query,
        AggregateQueryRequest request,
        int offset,
        int limit,
        CancellationToken cancellationToken)
    {
        if (string.IsNullOrWhiteSpace(request.GroupBy))
            throw new QueryValidationException("MISSING_GROUP_BY", "分组聚合必须提供 groupBy");

        var groupField = request.GroupBy.Trim();
        if (!Projectors.ContainsKey(groupField))
            throw new QueryValidationException("UNKNOWN_GROUP_FIELD", $"未知的分组字段：{groupField}", $"可用：{string.Join("、", Projectors.Keys)}");

        var metrics = request.Metrics is { Length: > 0 } ? request.Metrics : new[] { "count" };
        var scanned = await query.Take(MaxScanRows).ToListAsync(cancellationToken);
        var scanCapped = scanned.Count >= MaxScanRows;

        var groups = scanned
            .GroupBy(x => Projectors[groupField](x)?.ToString() ?? "(空)")
            .Select(g => new
            {
                key = g.Key,
                count = g.Count(),
                metrics = BuildMetrics(g.ToList(), metrics)
            })
            .OrderByDescending(x => x.count)
            .ToList();

        var page = groups.Skip(offset).Take(limit).ToList();

        int? aggregateTotal = null;
        string? hint = null;
        if (groups.Count == 0)
        {
            aggregateTotal = await baseQuery.CountAsync(cancellationToken);
            hint = aggregateTotal > 0
                ? $"当前过滤条件命中 0 条；该聚合在当前范围共 {aggregateTotal} 条。请勿反复调整条件试探。"
                : "该聚合没有任何数据，换聚合或直接作答。";
        }

        return new AggregateQueryResult
        {
            Aggregate = Name,
            Scope = ParseScope(request.Scope).ToString().ToLowerInvariant(),
            GroupBy = groupField,
            Count = page.Count,
            Total = groups.Count,
            Offset = offset,
            HasMore = offset + page.Count < groups.Count,
            ScanCapped = scanCapped,
            AggregateTotal = aggregateTotal,
            Hint = hint,
            Note = Note,
            Rows = page.Select(g =>
            {
                var row = new Dictionary<string, object?>(StringComparer.OrdinalIgnoreCase) { ["key"] = g.key };
                foreach (var (name, value) in g.metrics)
                    row[name] = value;
                return row;
            }).ToList()
        };
    }

    private Dictionary<string, double> BuildMetrics(List<T> rows, string[] metrics)
    {
        var result = new Dictionary<string, double>(StringComparer.OrdinalIgnoreCase);

        foreach (var metric in metrics)
        {
            if (string.Equals(metric, "count", StringComparison.OrdinalIgnoreCase))
            {
                result["count"] = rows.Count;
                continue;
            }

            if (!metric.StartsWith("sum:", StringComparison.OrdinalIgnoreCase))
                throw new QueryValidationException("UNSUPPORTED_METRIC", $"不支持的指标：{metric}", "metrics 仅支持 count 或 sum:字段名");

            var field = metric[4..].Trim();

            // 只认显式登记的可求和字段：不做 Expression.Compile（AOT 不允许运行时生成代码）
            if (!MetricFields.TryGetValue(field, out var metricSelector))
                throw new QueryValidationException(
                    "UNSUPPORTED_METRIC",
                    $"字段 {field} 不支持求和",
                    $"可用字段：{string.Join("、", MetricFields.Keys)}");

            result[$"sum:{field}"] = Math.Round(rows.Sum(metricSelector), 2);
        }

        return result;
    }

    private string[] ResolveFields(string[]? requested)
    {
        var fields = requested is { Length: > 0 } ? requested : DefaultFields;

        // 返回字段只影响投影，未知字段直接忽略（模型常凭直觉多写字段，不该因此失败）
        var valid = fields
            .Where(f => Projectors.ContainsKey(f) || IsTraceField(f))
            .ToArray();

        if (valid.Length == 0)
            throw new QueryValidationException(
                "EMPTY_FIELDS",
                $"没有可返回的字段：{string.Join(", ", fields)}",
                $"可用：{string.Join("、", Projectors.Keys)}");

        return valid;
    }

    private static bool IsTraceField(string name) =>
        name is "validFrom" or "validTo" or "deleted" or "uid";

    private IEnumerable<T> OrderRows(IEnumerable<T> rows, string? orderBy)
    {
        if (string.IsNullOrWhiteSpace(orderBy))
            return rows;

        var desc = orderBy.StartsWith('-');
        var field = desc ? orderBy[1..] : orderBy;
        if (!Projectors.ContainsKey(field))
            return rows;

        var selector = Projectors[field];
        return desc
            ? rows.OrderByDescending(x => selector(x) as IComparable)
            : rows.OrderBy(x => selector(x) as IComparable);
    }

    private Dictionary<string, object?> Project(T row, string[] fields)
    {
        var result = new Dictionary<string, object?>(StringComparer.OrdinalIgnoreCase);

        foreach (var field in fields)
        {
            result[field] = field switch
            {
                "validFrom" => row.ValidFrom,
                "validTo" => row.ValidTo,
                "deleted" => row.Deleted,
                "uid" => row.Uid,
                _ => Projectors[field](row)
            };
        }

        return result;
    }

    /// <summary>去重键：按返回字段的投影值拼接（用分隔符避免不同字段拼接后碰撞）</summary>
    private string ProjectKey(T row, string[] fields)
    {
        var projected = Project(row, fields);
        return string.Join('\u0001', fields.Select(field => projected[field]?.ToString() ?? string.Empty));
    }

    private static IQueryable<T> ApplyTextFilter(IQueryable<T> query, Expression<Func<T, string?>> selector, string value)
    {
        var contains = value.StartsWith('~');
        var target = contains ? value[1..] : value;

        if (target.Length == 0)
            throw new QueryValidationException("EMPTY_FILTER_VALUE", "过滤值不能为空", "文本精确匹配，~ 前缀表示包含");

        var body = contains
            ? (Expression)Expression.Call(
                selector.Body,
                StringContainsMethod,
                Expression.Constant(target))
            : Expression.Equal(selector.Body, Expression.Constant(target, typeof(string)));

        return query.Where(Expression.Lambda<Func<T, bool>>(body, selector.Parameters));
    }

    private static Expression<Func<T, bool>> BuildEquals(Expression<Func<T, int?>> selector, int value)
        => Expression.Lambda<Func<T, bool>>(
            Expression.Equal(selector.Body, Expression.Constant(value, typeof(int?))),
            selector.Parameters);

    private static Expression<Func<T, bool>> BuildGreaterOrEqual(Expression<Func<T, DateTime?>> selector, DateTime value)
        => Expression.Lambda<Func<T, bool>>(
            Expression.GreaterThanOrEqual(selector.Body, Expression.Constant(value, typeof(DateTime?))),
            selector.Parameters);

    private static Expression<Func<T, bool>> BuildLessOrEqual(Expression<Func<T, DateTime?>> selector, DateTime value)
        => Expression.Lambda<Func<T, bool>>(
            Expression.LessThanOrEqual(selector.Body, Expression.Constant(value, typeof(DateTime?))),
            selector.Parameters);
}
