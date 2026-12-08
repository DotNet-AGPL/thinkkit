using PolyType;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI报表关联条件（queryJoins JSON 契约）</summary>
[GenerateShape]
public partial class BiReportJoinCondition
{
    public string? LeftColumn { get; set; }
    public string? RightColumn { get; set; }
    public string? Operator { get; set; }
    public string? LeftTable { get; set; }
    public string? RightTable { get; set; }

    public string BuildJoinConditionSql(string leftTableName, string rightTableName)
    {
        var leftTable = !string.IsNullOrEmpty(LeftTable) ? LeftTable : leftTableName;
        var rightTable = !string.IsNullOrEmpty(RightTable) ? RightTable : rightTableName;
        var op = !string.IsNullOrEmpty(Operator) ? Operator : "=";
        return $"{leftTable}.{LeftColumn} {op} {rightTable}.{RightColumn}";
    }
}
