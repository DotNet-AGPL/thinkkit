using PolyType;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI报表查询参数配置（queryParams JSON 契约）</summary>
[GenerateShape]
public partial class BiReportParamConfig
{
    public string? ParamKey { get; set; }
    public string? ParamName { get; set; }
    public string? ParamType { get; set; }
    public bool? IsRequired { get; set; }
    public string? DictType { get; set; }
    public string? TableName { get; set; }
    public string? ColumnName { get; set; }
    public string? Operator { get; set; }
    public string? FieldName { get; set; }

    public string? GetColumnNameOrFieldName() => !string.IsNullOrEmpty(ColumnName) ? ColumnName : FieldName;
}
