using PolyType;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI报表关联查询配置（queryJoins JSON 契约）</summary>
[GenerateShape]
public partial class BiReportJoinConfig
{
    public string? JoinType { get; set; }
    public string? LeftTableName { get; set; }
    public string? RightTableName { get; set; }
    public List<BiReportJoinCondition>? JoinConditions { get; set; }
    public string? RightTableAlias { get; set; }
    public string? JoinTable { get; set; }
    public string? JoinAlias { get; set; }
    public string? JoinCondition { get; set; }

    public string BuildJoinSql()
    {
        var rightTable = !string.IsNullOrEmpty(RightTableName) ? RightTableName
            : (!string.IsNullOrEmpty(JoinTable) ? JoinTable : string.Empty);
        var rightAlias = !string.IsNullOrEmpty(RightTableAlias) ? RightTableAlias
            : (!string.IsNullOrEmpty(JoinAlias) ? JoinAlias : rightTable);
        var joinTypeSql = JoinType switch
        {
            "LEFT_JOIN" => "LEFT JOIN",
            "RIGHT_JOIN" => "RIGHT JOIN",
            "INNER_JOIN" => "INNER JOIN",
            "FULL_JOIN" => "FULL JOIN",
            "UNION_ALL" => "UNION ALL",
            _ => "LEFT JOIN"
        };

        var sql = $"{joinTypeSql} {rightTable}";
        if (rightAlias != rightTable)
            sql += $" AS {rightAlias}";
        sql += " ON ";

        if (JoinConditions != null && JoinConditions.Count > 0)
        {
            var conditions = JoinConditions.Select(c => c.BuildJoinConditionSql(LeftTableName ?? "", rightTable));
            sql += string.Join(" AND ", conditions);
        }
        else if (!string.IsNullOrEmpty(JoinCondition))
        {
            sql += JoinCondition;
        }
        else
        {
            sql += "1=1";
        }

        return sql;
    }
}
