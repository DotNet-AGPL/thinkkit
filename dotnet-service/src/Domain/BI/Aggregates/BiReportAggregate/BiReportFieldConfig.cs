using PolyType;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI报表查询字段配置（queryFields JSON 契约）</summary>
[GenerateShape]
public partial class BiReportFieldConfig
{
    public string? TableName { get; set; }
    public string? ColumnName { get; set; }
    public string? ColumnComment { get; set; }
    public string? Expression { get; set; }
    public string? FieldName { get; set; }
    public string? DisplayName { get; set; }
    public string? Alias { get; set; }
    public string? AggregateFunction { get; set; }
    public string? DataType { get; set; }
    public bool? IsDisplay { get; set; }
    public int? DisplayOrder { get; set; }
    public string? DictType { get; set; }
    public bool? IsGroupBy { get; set; }
    public bool? IsOrderBy { get; set; }
    public string? OrderDirection { get; set; }

    public string GetFieldExpression()
    {
        if (!string.IsNullOrEmpty(Expression)) return Expression;
        if (!string.IsNullOrEmpty(FieldName)) return FieldName;
        if (TableName != null && ColumnName != null) return $"{TableName}.{ColumnName}";
        return ColumnName ?? string.Empty;
    }
}
