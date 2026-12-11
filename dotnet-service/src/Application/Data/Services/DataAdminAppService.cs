using System.Globalization;
using Application.Data.Vo;
using Domain.Common;
using Domain.Data;
using Domain.Data.Aggregates.DataQueryLogAggregate;
using Domain.Data.Models;
using Microsoft.Extensions.Caching.Memory;

namespace Application.Data.Services;

/// <summary>
/// 数据管理（表浏览 + SQL 操作台）。
/// <para>权限码在端点层校验（sys:data 浏览 / sys:data:write 写入），本层只做业务编排。</para>
/// </summary>
[Scoped]
public class DataAdminAppService
{
    private const string TablesCacheKey = "data-admin:tables";
    private static readonly TimeSpan TablesCacheTtl = TimeSpan.FromSeconds(30);

    private readonly IDbIntrospector _introspector;
    private readonly IDataSqlExecutor _executor;
    private readonly IDataQueryLogRepository _logRepository;
    private readonly IMemoryCache _cache;

    public DataAdminAppService(
        IDbIntrospector introspector,
        IDataSqlExecutor executor,
        IDataQueryLogRepository logRepository,
        IMemoryCache cache)
    {
        _introspector = introspector;
        _executor = executor;
        _logRepository = logRepository;
        _cache = cache;
    }

    /// <summary>表列表（30s 缓存，避免每次刷新都对全表 COUNT）</summary>
    public async Task<List<DataAdminVo.Table>> GetTablesAsync(CancellationToken cancellationToken = default)
    {
        if (_cache.TryGetValue(TablesCacheKey, out List<DataAdminVo.Table>? cached) && cached is not null)
            return cached;

        var tables = await _introspector.GetTablesAsync(cancellationToken);
        var list = tables.Select(ToVo).ToList();
        _cache.Set(TablesCacheKey, list, TablesCacheTtl);
        return list;
    }

    /// <summary>表详情（列 / 索引 / DDL）</summary>
    public async Task<DataAdminVo.TableDetail> GetTableAsync(string tableName, CancellationToken cancellationToken = default)
    {
        var detail = await _introspector.GetTableAsync(tableName, cancellationToken);
        return ToVo(detail);
    }

    /// <summary>分页读取表数据</summary>
    public async Task<DataAdminVo.TableRows> GetRowsAsync(TableRowsQuery query, CancellationToken cancellationToken = default)
    {
        var rows = await _introspector.QueryRowsAsync(query, cancellationToken);
        return ToVo(rows);
    }

    /// <summary>
    /// 执行 SQL。写操作需二次确认文本：
    /// UPDATE 填目标表名，DELETE 填 DELETE；其它语句不需要。
    /// </summary>
    public async Task<DataAdminVo.Execute> ExecuteAsync(
        SqlExecuteRequest request,
        string? confirm,
        CancellationToken cancellationToken = default)
    {
        var analysis = SqlGuard.Analyze(request.Sql);

        if (analysis.IsDml && !request.AllowDml)
            throw new BusinessException(403, "当前入口只允许查询，写操作请使用执行接口");

        ValidateConfirm(analysis, confirm);

        var result = await _executor.ExecuteAsync(request, cancellationToken);
        return ToVo(result);
    }

    /// <summary>执行历史（倒序分页）</summary>
    public async Task<PageResult<DataAdminVo.QueryLog>> GetHistoryAsync(
        int page,
        int size,
        CancellationToken cancellationToken = default)
    {
        var paged = await _logRepository.GetHistoryAsync(page, size);

        return new PageResult<DataAdminVo.QueryLog>
        {
            Records = paged.Records.Select(ToVo).ToList(),
            Total = paged.Total,
            Size = paged.Size,
            Current = paged.Current
        };
    }

    // ==================== 校验 ====================

    private static void ValidateConfirm(SqlAnalysis analysis, string? confirm)
    {
        if (analysis.Kind != SqlStatementKind.Dml)
            return;

        var expected = analysis.PrimaryKeyword switch
        {
            "UPDATE" => analysis.Tables.Count > 0 ? analysis.Tables[0] : null,
            "DELETE" => "DELETE",
            _ => null
        };

        if (expected is null)
            return;

        if (!string.Equals(confirm?.Trim(), expected, StringComparison.OrdinalIgnoreCase))
            throw new BusinessException(400, $"请输入确认文本「{expected}」后再执行");
    }

    // ==================== 映射 ====================

    private static DataAdminVo.Table ToVo(TableSummary model) => new()
    {
        Name = model.Name,
        Comment = model.Comment,
        RowCount = model.RowCount,
        ColumnCount = model.ColumnCount,
        IsScd2 = model.IsScd2
    };

    private static DataAdminVo.Column ToVo(TableColumn model) => new()
    {
        Name = model.Name,
        DataType = model.DataType,
        NotNull = model.NotNull,
        IsPrimaryKey = model.IsPrimaryKey,
        DefaultValue = model.DefaultValue,
        Comment = model.Comment,
        IsSensitive = model.IsSensitive
    };

    private static DataAdminVo.Index ToVo(TableIndex model) => new()
    {
        Name = model.Name,
        Unique = model.Unique,
        Columns = model.Columns
    };

    private static DataAdminVo.TableDetail ToVo(TableDetail model) => new()
    {
        Name = model.Name,
        Comment = model.Comment,
        Ddl = model.Ddl,
        IsScd2 = model.IsScd2,
        Columns = model.Columns.Select(ToVo).ToList(),
        Indexes = model.Indexes.Select(ToVo).ToList()
    };

    private static DataAdminVo.TableRows ToVo(TableRows model) => new()
    {
        Table = model.Table,
        Columns = model.Columns,
        Rows = model.Rows.Select(ToDisplayRow).ToList(),
        Total = model.Total,
        Page = model.Page,
        Size = model.Size,
        DurationMs = model.DurationMs,
        IncludeHistory = model.IncludeHistory
    };

    private static DataAdminVo.Execute ToVo(SqlExecution model) => new()
    {
        Kind = model.Kind.ToString(),
        Keyword = model.Keyword,
        Columns = model.Columns,
        Rows = model.Rows.Select(ToDisplayRow).ToList(),
        AffectedRows = model.AffectedRows,
        DurationMs = model.DurationMs,
        Truncated = model.Truncated,
        IsScd2Table = model.IsScd2Table,
        BackupFile = model.BackupFile
    };

    private static DataAdminVo.QueryLog ToVo(DataQueryLog model) => new()
    {
        Id = model.Id,
        OperatorCode = model.OperatorCode,
        OperatorName = model.OperatorName,
        SqlText = model.SqlText,
        StatementType = model.StatementType,
        TargetTable = model.TargetTable,
        AffectedRows = model.AffectedRows,
        DurationMs = model.DurationMs,
        Success = model.Success,
        ErrorMessage = model.ErrorMessage,
        IpAddress = model.IpAddress,
        CreateTime = model.CreateTime
    };

    private static Dictionary<string, string?> ToDisplayRow(Dictionary<string, object?> row)
        => row.ToDictionary(
            kv => kv.Key,
            kv => kv.Value is null ? null : Convert.ToString(kv.Value, CultureInfo.InvariantCulture),
            StringComparer.OrdinalIgnoreCase);
}
