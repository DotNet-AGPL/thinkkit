namespace Application.Ai.Tools;

/// <summary>聚合查询请求（模型通过工具参数传入）</summary>
public sealed class AggregateQueryRequest
{
    /// <summary>范围：current（当前版本，默认）/ all（含历史与已删）/ asOf（时间点快照）</summary>
    public string? Scope { get; set; }

    /// <summary>时间点（scope=asOf 时必填）</summary>
    public DateTime? AsOf { get; set; }

    /// <summary>
    /// 过滤条件。文本字段：<c>值</c> 精确匹配，<c>~值</c> 包含；日期字段：<c>字段From</c> / <c>字段To</c> 区间；数字字段：精确匹配。
    /// </summary>
    public Dictionary<string, string>? Filters { get; set; }

    /// <summary>返回字段（不传用默认字段集）</summary>
    public string[]? Fields { get; set; }

    /// <summary>排序字段（前缀 - 表示倒序）</summary>
    public string? OrderBy { get; set; }

    /// <summary>返回行数上限（不超过 MaxRows）</summary>
    public int? Limit { get; set; }

    /// <summary>分页起点（默认 0）</summary>
    public int? Offset { get; set; }

    /// <summary>按返回字段去重（默认 false）</summary>
    public bool? Distinct { get; set; }

    /// <summary>分组字段</summary>
    public string? GroupBy { get; set; }

    /// <summary>聚合指标：count / sum:字段名</summary>
    public string[]? Metrics { get; set; }
}
