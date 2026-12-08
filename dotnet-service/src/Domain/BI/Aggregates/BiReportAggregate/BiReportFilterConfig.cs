using PolyType;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI报表筛选条件配置（queryWhere JSON 契约 / 执行请求筛选）</summary>
[GenerateShape]
public partial class BiReportFilterConfig
{
    public string? TableName { get; set; }
    public string? ColumnName { get; set; }
    public string? ColumnComment { get; set; }
    public string? Operator { get; set; }
    public string? Expression { get; set; }
    public string? ValueType { get; set; }
    public string? ParamKey { get; set; }
    public string? ParamName { get; set; }
    public string? ParamType { get; set; }
    public bool? IsRequired { get; set; }
    public string? Value { get; set; }
}
