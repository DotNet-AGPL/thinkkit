using Application.BI.BiReports.Dto;
using Domain.BI.Aggregates.BiReportAggregate;
using Domain.Common;

namespace Application.BI.BiReports.Services;

/// <summary>
/// BI 报表 SQL 构造：把报表配置（查询字段 / 关联 / 筛选 / 排序）拼装成可执行 SQL。
/// 只做字符串构造，不访问数据库。
/// </summary>
[Scoped]
public class BiReportQueryBuilder
{
    public string BuildQuerySql(BiReport report, Dictionary<string, object?> parameters,
        List<BiReportFilterConfig>? dynamicFilters = null,
        List<BiReportViewDto.ExecuteDto.SortDto>? dynamicSorts = null)
    {
        if (!string.IsNullOrWhiteSpace(report.QuerySql))
            return report.QuerySql!;

        var sql = new System.Text.StringBuilder("SELECT ");

        var fields = !string.IsNullOrWhiteSpace(report.QueryFields)
            ? BiReport.ParseConfigList<BiReportFieldConfig>(report.QueryFields)
            : null;

        if (fields is { Count: > 0 })
        {
            var selectFields = new List<string>();
            foreach (var field in fields)
            {
                if (field.IsDisplay == false)
                    continue;

                var fieldExpr = new System.Text.StringBuilder();
                var fieldExpression = field.GetFieldExpression();

                if (!string.IsNullOrWhiteSpace(field.AggregateFunction) &&
                    !"NONE".Equals(field.AggregateFunction, StringComparison.OrdinalIgnoreCase))
                {
                    fieldExpr.Append(field.AggregateFunction).Append('(').Append(fieldExpression).Append(')');
                }
                else
                {
                    fieldExpr.Append(fieldExpression);
                }

                var alias = string.IsNullOrWhiteSpace(field.Alias) ? GenerateFieldAlias(field) : field.Alias;
                if (!string.IsNullOrWhiteSpace(alias))
                    fieldExpr.Append(" AS ").Append(alias);

                selectFields.Add(fieldExpr.ToString());
            }

            sql.Append(selectFields.Count > 0 ? string.Join(", ", selectFields) : "*");
        }
        else
        {
            sql.Append('*');
        }

        sql.Append(" FROM ").Append(report.TableName);

        var joinClause = BuildJoinClause(report);
        if (!string.IsNullOrWhiteSpace(joinClause))
            sql.Append(' ').Append(joinClause);

        var whereClause = BuildWhereClause(report, parameters, dynamicFilters);
        if (!string.IsNullOrWhiteSpace(whereClause))
            sql.Append(" WHERE ").Append(whereClause);

        if (!string.IsNullOrWhiteSpace(report.QueryGroupBy))
            sql.Append(" GROUP BY ").Append(report.QueryGroupBy);

        if (!string.IsNullOrWhiteSpace(report.QueryHaving))
            sql.Append(" HAVING ").Append(report.QueryHaving);

        var orderByClause = BuildOrderByClause(report, dynamicSorts);
        if (!string.IsNullOrWhiteSpace(orderByClause))
            sql.Append(" ORDER BY ").Append(orderByClause);

        return sql.ToString();
    }

    private string? BuildJoinClause(BiReport report)
    {
        if (string.IsNullOrWhiteSpace(report.QueryJoins))
            return null;

        var joins = BiReport.ParseConfigList<BiReportJoinConfig>(report.QueryJoins);
        if (joins is not { Count: > 0 })
            return null;

        var clauses = joins
            .Select(j => j.BuildJoinSql())
            .Where(s => !string.IsNullOrWhiteSpace(s))
            .ToList();

        return clauses.Count > 0 ? string.Join(" ", clauses) : null;
    }

    private string? BuildWhereClause(BiReport report, Dictionary<string, object?> parameters,
        List<BiReportFilterConfig>? dynamicFilters)
    {
        var allConditions = new List<string>();

        var queryWhere = report.QueryWhere;
        if (!string.IsNullOrWhiteSpace(queryWhere))
        {
            if (queryWhere.TrimStart().StartsWith("["))
            {
                var filters = BiReport.ParseConfigList<BiReportFilterConfig>(queryWhere);
                if (filters is { Count: > 0 })
                {
                    foreach (var filter in filters)
                    {
                        var condition = BuildFilterCondition(filter, parameters);
                        if (!string.IsNullOrWhiteSpace(condition))
                            allConditions.Add(condition!);
                    }
                }
            }
            else
            {
                allConditions.Add(queryWhere);
            }
        }

        if (allConditions.Count == 0 && !string.IsNullOrWhiteSpace(report.QueryParams))
        {
            var conditionFromParams = BuildWhereFromQueryParams(report, parameters);
            if (!string.IsNullOrWhiteSpace(conditionFromParams))
                allConditions.Add(conditionFromParams!);
        }

        if (dynamicFilters is { Count: > 0 })
        {
            foreach (var filter in dynamicFilters)
            {
                var condition = BuildFilterCondition(filter, parameters);
                if (!string.IsNullOrWhiteSpace(condition))
                    allConditions.Add(condition!);
            }
        }

        return allConditions.Count == 0 ? null : string.Join(" AND ", allConditions);
    }

    private string? BuildWhereFromQueryParams(BiReport report, Dictionary<string, object?> parameters)
    {
        if (string.IsNullOrWhiteSpace(report.QueryParams))
            return null;

        var paramConfigs = BiReport.ParseConfigList<BiReportParamConfig>(report.QueryParams);
        if (paramConfigs is not { Count: > 0 })
            return null;

        var conditions = new List<string>();
        foreach (var paramConfig in paramConfigs)
        {
            var paramKey = paramConfig.ParamKey;
            if (string.IsNullOrWhiteSpace(paramKey))
                continue;

            if (parameters == null || !parameters.ContainsKey(paramKey))
                continue;

            var paramValue = parameters[paramKey];
            if (paramValue == null || string.IsNullOrWhiteSpace(paramValue.ToString()))
                continue;

            var tableName = paramConfig.TableName;
            var columnName = paramConfig.GetColumnNameOrFieldName();
            if (string.IsNullOrWhiteSpace(tableName) || string.IsNullOrWhiteSpace(columnName))
                continue;

            var op = string.IsNullOrWhiteSpace(paramConfig.Operator) ? "LIKE" : paramConfig.Operator!;
            var expression = $"{tableName}.{columnName}";
            var condition = BuildConditionFromParam(expression, op, paramValue.ToString()!, paramConfig.ParamType);
            if (!string.IsNullOrWhiteSpace(condition))
                conditions.Add(condition!);
        }

        return conditions.Count == 0 ? null : string.Join(" AND ", conditions);
    }

    private string? BuildConditionFromParam(string expression, string op, string value, string? paramType)
    {
        if (string.IsNullOrWhiteSpace(value))
            return null;

        var opUpper = op.ToUpperInvariant();
        switch (opUpper)
        {
            case "LIKE":
                return $"{expression} LIKE '%{EscapeSqlValue(value)}%'";
            case "NOT_LIKE":
                return $"{expression} NOT LIKE '%{EscapeSqlValue(value)}%'";
            case "LEFT_LIKE":
                return $"{expression} LIKE '{EscapeSqlValue(value)}%'";
            case "RIGHT_LIKE":
                return $"{expression} LIKE '%{EscapeSqlValue(value)}'";
            case "IN":
                return $"{expression} IN ({FormatInValues(value)})";
            case "NOT_IN":
                return $"{expression} NOT IN ({FormatInValues(value)})";
            case "BETWEEN":
                var betweenValues = value.Split(',');
                if (betweenValues.Length == 2)
                    return $"{expression} BETWEEN '{EscapeSqlValue(betweenValues[0].Trim())}' AND '{EscapeSqlValue(betweenValues[1].Trim())}'";
                return null;
            case "IS_NULL":
                return $"{expression} IS NULL";
            case "IS_NOT_NULL":
                return $"{expression} IS NOT NULL";
            default:
                return $"{expression} {op} {FormatParamValue(value, paramType)}";
        }
    }

    private string? BuildOrderByClause(BiReport report, List<BiReportViewDto.ExecuteDto.SortDto>? dynamicSorts)
    {
        if (dynamicSorts is { Count: > 0 })
        {
            var clauses = dynamicSorts
                .OrderBy(s => s.Priority ?? int.MaxValue)
                .Select(s => s.ToOrderByClause())
                .Where(s => !string.IsNullOrWhiteSpace(s))
                .ToList();
            if (clauses.Count > 0)
                return string.Join(", ", clauses);
        }

        if (!string.IsNullOrWhiteSpace(report.QueryOrderBy))
            return report.QueryOrderBy;

        if (!string.IsNullOrWhiteSpace(report.QueryFields))
        {
            var fields = BiReport.ParseConfigList<BiReportFieldConfig>(report.QueryFields);
            if (fields is { Count: > 0 })
            {
                var sortFields = fields
                    .Where(f => f.IsOrderBy == true)
                    .OrderBy(f => f.DisplayOrder ?? int.MaxValue)
                    .ToList();

                if (sortFields.Count > 0)
                {
                    var clauses = sortFields.Select(f =>
                    {
                        var name = !string.IsNullOrWhiteSpace(f.Alias) ? f.Alias! : f.GetFieldExpression();
                        var direction = "DESC".Equals(f.OrderDirection, StringComparison.OrdinalIgnoreCase) ? "DESC" : "ASC";
                        return $"{name} {direction}";
                    }).ToList();
                    return string.Join(", ", clauses);
                }
            }
        }

        return null;
    }

    private string? BuildFilterCondition(BiReportFilterConfig filter, Dictionary<string, object?> parameters)
    {
        var expression = filter.Expression;
        if (string.IsNullOrWhiteSpace(expression))
            expression = $"{filter.TableName}.{filter.ColumnName}";

        var op = string.IsNullOrWhiteSpace(filter.Operator) ? "=" : filter.Operator!;

        if ("IS_NULL".Equals(op, StringComparison.OrdinalIgnoreCase))
            return $"{expression} IS NULL";
        if ("IS_NOT_NULL".Equals(op, StringComparison.OrdinalIgnoreCase))
            return $"{expression} IS NOT NULL";

        string? rawValue;
        var paramType = filter.ParamType;

        if ("param".Equals(filter.ValueType, StringComparison.OrdinalIgnoreCase))
        {
            var paramKey = filter.ParamKey;
            if (parameters != null && paramKey != null && parameters.ContainsKey(paramKey))
            {
                var paramValue = parameters[paramKey];
                if (paramValue == null)
                    return null;
                rawValue = paramValue.ToString();
                if (string.IsNullOrWhiteSpace(rawValue))
                    return null;
            }
            else
            {
                return null;
            }
        }
        else
        {
            rawValue = filter.Value;
            if (string.IsNullOrWhiteSpace(rawValue))
                return null;
            paramType = "STRING";
        }

        var opUpper = op.ToUpperInvariant();
        switch (opUpper)
        {
            case "LIKE":
                return $"{expression} LIKE '%{EscapeSqlValue(rawValue)}%'";
            case "NOT_LIKE":
                return $"{expression} NOT LIKE '%{EscapeSqlValue(rawValue)}%'";
            case "LEFT_LIKE":
                return $"{expression} LIKE '{EscapeSqlValue(rawValue)}%'";
            case "RIGHT_LIKE":
                return $"{expression} LIKE '%{EscapeSqlValue(rawValue)}'";
            case "IN":
                return $"{expression} IN ({FormatInValues(rawValue!)})";
            case "NOT_IN":
                return $"{expression} NOT IN ({FormatInValues(rawValue!)})";
            case "BETWEEN":
                var betweenValues = rawValue!.Split(',');
                if (betweenValues.Length == 2)
                    return $"{expression} BETWEEN '{EscapeSqlValue(betweenValues[0].Trim())}' AND '{EscapeSqlValue(betweenValues[1].Trim())}'";
                return null;
            default:
                return $"{expression} {op} {FormatParamValue(rawValue!, paramType)}";
        }
    }

    private static string FormatParamValue(string value, string? paramType)
    {
        if (string.IsNullOrEmpty(value))
            return "NULL";
        if ("NUMBER".Equals(paramType, StringComparison.OrdinalIgnoreCase))
            return value;
        return $"'{EscapeSqlValue(value)}'";
    }

    private static string FormatInValues(string value)
    {
        var values = value.Split(',');
        return string.Join(", ", values.Select(v => $"'{EscapeSqlValue(v.Trim())}'"));
    }

    private static string EscapeSqlValue(string? value)
    {
        return value?.Replace("'", "''") ?? "";
    }

    public static string GenerateFieldAlias(BiReportFieldConfig field)
    {
        var tableName = field.TableName;
        var columnName = field.ColumnName;

        if (!string.IsNullOrWhiteSpace(tableName) && !string.IsNullOrWhiteSpace(columnName))
        {
            var cleanTable = tableName!.Contains('.') ? tableName[(tableName.LastIndexOf('.') + 1)..] : tableName;
            return $"{cleanTable}_{columnName}";
        }

        var expression = field.GetFieldExpression();
        if (!string.IsNullOrWhiteSpace(expression) && expression.Contains('.'))
        {
            var parts = expression.Split('.');
            if (parts.Length == 2)
            {
                var table = parts[0].Trim();
                var column = parts[1].Trim();
                var cleanTable = table.Contains('.') ? table[(table.LastIndexOf('.') + 1)..] : table;
                return $"{cleanTable}_{column}";
            }
        }

        return expression;
    }

    public static int GetValidPageSize(BiReport report, int requestPageSize)
    {
        var max = report.MaxPageSize > 0 ? report.MaxPageSize : 1000;
        var defaultSize = report.PageSize > 0 ? report.PageSize : 20;
        var size = requestPageSize > 0 ? requestPageSize : defaultSize;
        return Math.Min(size, max);
    }
}