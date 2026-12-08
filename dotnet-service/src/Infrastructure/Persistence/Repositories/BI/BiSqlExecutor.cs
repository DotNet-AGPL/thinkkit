using System.Data;
using System.Data.Common;
using System.Diagnostics;
using System.Globalization;
using System.Text.Json;
using System.Text.RegularExpressions;
using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.BI.Aggregates.BiReportAggregate;
using Domain.Common;

using Microsoft.AspNetCore.Http;
namespace Infrastructure.Persistence.Repositories.BI;

/// <summary>BI原生SQL执行器实现（SQLite/关系型）</summary>
[Scoped(typeof(IBiSqlExecutor))]
public class BiSqlExecutor : IBiSqlExecutor
{
    private readonly AppDbContext _dbContext;

    public BiSqlExecutor(AppDbContext dbContext)
    {
        _dbContext = dbContext;
    }

    private static readonly Regex DangerousPattern = new(
        @"(?i)(;\s*)?\b(DROP|DELETE|TRUNCATE|ALTER|CREATE|GRANT|REVOKE|EXEC|EXECUTE)\b|(XP_|SP_)|\bUNION\b\s+\bSELECT\b|\bINSERT\s+INTO\b|\bUPDATE\s+\w+\s+SET\b|--\s*$|(/\*.*\*/)",
        RegexOptions.Compiled);

    private static readonly Regex ParamPattern = new(@"\$\{(\w+)\}|#\{(\w+)\}", RegexOptions.Compiled);
    private static readonly Regex DateFormatPattern = new(@"#\{(\w+):([^}]+)\}", RegexOptions.Compiled);

    public async Task<BiQueryResult> ExecuteQueryAsync(string sql, Dictionary<string, object?>? parameters, int? pageNum = null, int? pageSize = null)
    {
        var sw = Stopwatch.StartNew();
        var processedSql = ReplaceParameters(sql, parameters);

        if (!ValidateSqlSafety(processedSql))
            throw new BusinessException(StatusCodes.Status400BadRequest, "SQL语句存在安全风险，拒绝执行");

        var connection = _dbContext.Database.GetDbConnection();
        if (connection.State != ConnectionState.Open)
            await connection.OpenAsync();

        long total = 0;
        List<Dictionary<string, object?>> data;
        var needPagination = pageNum is > 0 && pageSize is > 0;

        if (needPagination)
        {
            var countSql = BuildCountSql(processedSql);
            total = await ExecuteScalarLongAsync(connection, countSql);
            var paginationSql = BuildPaginationSql(processedSql, pageNum!.Value, pageSize!.Value);
            data = await QueryAsync(connection, paginationSql);
        }
        else
        {
            data = await QueryAsync(connection, processedSql);
        }

        sw.Stop();
        return new BiQueryResult
        {
            Data = data,
            Total = total,
            ExecutionTime = sw.ElapsedMilliseconds
        };
    }

    private static async Task<long> ExecuteScalarLongAsync(DbConnection connection, string sql)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = sql;
        var result = await command.ExecuteScalarAsync();
        if (result == null || result == DBNull.Value)
            return 0;
        return Convert.ToInt64(result, CultureInfo.InvariantCulture);
    }

    private static async Task<List<Dictionary<string, object?>>> QueryAsync(DbConnection connection, string sql)
    {
        var list = new List<Dictionary<string, object?>>();
        await using var command = connection.CreateCommand();
        command.CommandText = sql;

        await using var reader = await command.ExecuteReaderAsync();
        while (await reader.ReadAsync())
        {
            var row = new Dictionary<string, object?>();
            for (var i = 0; i < reader.FieldCount; i++)
            {
                var value = reader.IsDBNull(i) ? null : reader.GetValue(i);
                row[reader.GetName(i)] = value;
            }
            list.Add(row);
        }

        return list;
    }

    private static bool ValidateSqlSafety(string sql)
    {
        if (string.IsNullOrWhiteSpace(sql))
            return false;

        if (DangerousPattern.IsMatch(sql))
            return false;

        return sql.TrimStart().StartsWith("SELECT", StringComparison.OrdinalIgnoreCase);
    }

    private static string BuildPaginationSql(string sql, int pageNum, int pageSize)
    {
        if (pageNum <= 0 || pageSize <= 0)
            return sql;

        var offset = (pageNum - 1) * pageSize;
        return $"{sql} LIMIT {offset}, {pageSize}";
    }

    private static string BuildCountSql(string sql)
    {
        var processed = Regex.Replace(sql, @"(?i)\s+ORDER\s+BY\s+[^)]+$", "");
        return $"SELECT COUNT(1) FROM ({processed}) AS _count_wrapper";
    }

    private static string ReplaceParameters(string sql, Dictionary<string, object?>? parameters)
    {
        if (parameters == null || parameters.Count == 0)
            return sql;

        var result = sql;

        // #{name:format}
        result = DateFormatPattern.Replace(result, match =>
        {
            var name = match.Groups[1].Value;
            var format = match.Groups[2].Value;
            if (!parameters.TryGetValue(name, out var value) || value == null)
                return match.Value;
            return $"'{FormatDate(value, format)}'";
        });

        // ${name} 原样替换；#{name} 按类型转义
        result = ParamPattern.Replace(result, match =>
        {
            var isDirect = match.Groups[1].Success;
            var name = isDirect ? match.Groups[1].Value : match.Groups[2].Value;
            if (!parameters.TryGetValue(name, out var value) || value == null)
                return match.Value;
            return isDirect ? Convert.ToString(value, CultureInfo.InvariantCulture) ?? "" : FormatParamValue(value);
        });

        return result;
    }

    private static string FormatDate(object value, string format)
    {
        value = NormalizeJsonValue(value)!;
        return value switch
        {
            DateTime dt => dt.ToString(format, CultureInfo.InvariantCulture),
            DateOnly d => d.ToString(format, CultureInfo.InvariantCulture),
            _ => Convert.ToString(value, CultureInfo.InvariantCulture) ?? ""
        };
    }

    private static object? NormalizeJsonValue(object? value)
    {
        if (value is not JsonElement element)
            return value;

        return element.ValueKind switch
        {
            JsonValueKind.Null or JsonValueKind.Undefined => null,
            JsonValueKind.String => element.GetString(),
            JsonValueKind.Number => element.TryGetInt64(out var l) ? l : element.GetDouble(),
            JsonValueKind.True => true,
            JsonValueKind.False => false,
            JsonValueKind.Array => element.EnumerateArray().Select(e => NormalizeJsonValue(e)).ToList(),
            _ => element.GetRawText()
        };
    }

    private static string FormatParamValue(object? value)
    {
        value = NormalizeJsonValue(value);
        switch (value)
        {
            case null:
                return "NULL";
            case string s:
                return $"'{EscapeSql(s)}'";
            case DateTime dt:
                return $"'{dt:yyyy-MM-dd HH:mm:ss}'";
            case DateOnly d:
                return $"'{d:yyyy-MM-dd}'";
            case bool b:
                return b ? "1" : "0";
            case System.Collections.IEnumerable enumerable when value is not string:
                var items = new List<string>();
                foreach (var item in enumerable)
                {
                    items.Add(item switch
                    {
                        null => "NULL",
                        string str => $"'{EscapeSql(str)}'",
                        _ => Convert.ToString(item, CultureInfo.InvariantCulture) ?? "NULL"
                    });
                }
                return string.Join(",", items);
            case IFormattable formattable:
                return formattable.ToString(null, CultureInfo.InvariantCulture);
            default:
                return $"'{EscapeSql(value.ToString() ?? "")}'";
        }
    }

    private static string EscapeSql(string? value)
    {
        if (value == null) return "";
        return value.Replace("'", "''")
            .Replace("\\", "\\\\")
            .Replace("\0", "\\0")
            .Replace("\n", "\\n")
            .Replace("\r", "\\r");
    }
}
