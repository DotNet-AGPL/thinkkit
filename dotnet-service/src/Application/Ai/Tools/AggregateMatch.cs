namespace Application.Ai.Tools;

/// <summary>聚合检索结果（search_tools 返回，命中时带字段与过滤说明）</summary>
public sealed class AggregateMatch
{
    /// <summary>聚合名（用于 query_aggregate 的 aggregate 参数）</summary>
    public string Aggregate { get; init; } = string.Empty;

    /// <summary>一句话说明</summary>
    public string Summary { get; init; } = string.Empty;

    /// <summary>字段与过滤条件（仅在命中时返回，未命中时省略以省 token）</summary>
    public string? Detail { get; init; }
}
