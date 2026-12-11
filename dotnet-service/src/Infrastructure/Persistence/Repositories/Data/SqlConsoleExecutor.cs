using System.Data;
using System.Data.Common;
using System.Diagnostics;
using Domain.Common;
using Domain.Data;
using Domain.Data.Aggregates.DataQueryLogAggregate;
using Domain.Data.Models;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Storage;
using Microsoft.Extensions.Logging;

namespace Infrastructure.Persistence.Repositories.Data;

/// <summary>
/// SQL 操作台执行器（查询 / 增删改 + 审计）。
/// <para>固定策略：单语句、UPDATE/DELETE 必须带 WHERE、DDL 拒绝、写前自动备份、超时 30s、行数上限 1000。</para>
/// <para>写操作与审计日志同一事务提交；失败回滚后补一条失败日志（不掩盖原始错误）。</para>
/// </summary>
[Scoped(typeof(IDataSqlExecutor))]
public class SqlConsoleExecutor : IDataSqlExecutor
{
    private readonly AppDbContext _dbContext;
    private readonly IDbIntrospector _introspector;
    private readonly IDataQueryLogRepository _logRepository;
    private readonly ILogger<SqlConsoleExecutor> _logger;

    public SqlConsoleExecutor(
        AppDbContext dbContext,
        IDbIntrospector introspector,
        IDataQueryLogRepository logRepository,
        ILogger<SqlConsoleExecutor> logger)
    {
        _dbContext = dbContext;
        _introspector = introspector;
        _logRepository = logRepository;
        _logger = logger;
    }

    /// <inheritdoc />
    public async Task<SqlExecution> ExecuteAsync(SqlExecuteRequest request, CancellationToken cancellationToken = default)
    {
        var analysis = SqlGuard.Validate(request.Sql);

        if (analysis.IsDml && !request.AllowDml)
            throw new BusinessException(403, "当前入口只允许查询，写操作请使用执行接口");

        var isScd2 = await AnyScd2Async(analysis.Tables, cancellationToken);

        if (analysis.IsDml && isScd2)
        {
            _logger.LogWarning(
                "数据管理：直接写拉链表 {Tables}（操作人 {Operator}），版本链可能被绕过",
                string.Join(",", analysis.Tables), request.OperatorCode);
        }

        return analysis.IsDml
            ? await ExecuteDmlAsync(request, analysis, isScd2, cancellationToken)
            : await ExecuteQueryAsync(request, analysis, isScd2, cancellationToken);
    }

    // ==================== 查询 ====================

    private async Task<SqlExecution> ExecuteQueryAsync(
        SqlExecuteRequest request,
        SqlAnalysis analysis,
        bool isScd2,
        CancellationToken cancellationToken)
    {
        var stopwatch = Stopwatch.StartNew();
        var columns = new List<string>();
        var rows = new List<Dictionary<string, object?>>();
        var truncated = false;

        try
        {
            var connection = await OpenAsync(cancellationToken);
            await using var command = connection.CreateCommand();
            command.CommandText = request.Sql;
            command.CommandTimeout = DataAdminConstants.CommandTimeoutSeconds;

            await using var reader = await command.ExecuteReaderAsync(cancellationToken);
            for (var i = 0; i < reader.FieldCount; i++)
                columns.Add(reader.GetName(i));

            while (await reader.ReadAsync(cancellationToken))
            {
                if (rows.Count >= DataAdminConstants.MaxRows)
                {
                    truncated = true;
                    break;
                }

                var row = new Dictionary<string, object?>(reader.FieldCount, StringComparer.OrdinalIgnoreCase);
                for (var i = 0; i < reader.FieldCount; i++)
                {
                    var name = reader.GetName(i);
                    row[name] = reader.IsDBNull(i) ? null : DataMasker.Display(name, reader.GetValue(i));
                }

                rows.Add(row);
            }

            stopwatch.Stop();

            await WriteLogAsync(BuildLog(
                analysis, request, success: true, affectedRows: rows.Count,
                durationMs: stopwatch.ElapsedMilliseconds, error: null, isScd2: isScd2));

            return new SqlExecution
            {
                Kind = SqlStatementKind.Query,
                Keyword = analysis.PrimaryKeyword,
                Columns = columns,
                Rows = rows,
                AffectedRows = rows.Count,
                DurationMs = stopwatch.ElapsedMilliseconds,
                Truncated = truncated,
                IsScd2Table = isScd2
            };
        }
        catch (Exception ex)
        {
            stopwatch.Stop();
            _logger.LogError(ex, "数据管理查询失败：{Sql}", Truncate(request.Sql, DataAdminConstants.MaxSqlLength));

            await WriteLogAsync(BuildLog(
                analysis, request, success: false, affectedRows: 0,
                durationMs: stopwatch.ElapsedMilliseconds, error: Truncate(ex.Message, 900), isScd2: isScd2));

            if (ex is BusinessException)
                throw;

            throw new BusinessException(400, "查询失败：" + ex.Message);
        }
    }

    // ==================== 写操作 ====================

    private async Task<SqlExecution> ExecuteDmlAsync(
        SqlExecuteRequest request,
        SqlAnalysis analysis,
        bool isScd2,
        CancellationToken cancellationToken)
    {
        // 备份必须在事务之外执行（VACUUM 不能跑在事务里）
        var backupFile = await BackupAsync(cancellationToken);

        var stopwatch = Stopwatch.StartNew();
        await using var transaction = await _dbContext.Database.BeginTransactionAsync(cancellationToken);
        DataQueryLog? successLog = null;

        try
        {
            var connection = _dbContext.Database.GetDbConnection();
            await using var command = connection.CreateCommand();
            command.Transaction = transaction.GetDbTransaction();
            command.CommandText = request.Sql;
            command.CommandTimeout = DataAdminConstants.CommandTimeoutSeconds;

            var affectedRows = await command.ExecuteNonQueryAsync(cancellationToken);
            stopwatch.Stop();

            successLog = BuildLog(
                analysis, request, success: true, affectedRows: affectedRows,
                durationMs: stopwatch.ElapsedMilliseconds, error: null, isScd2: isScd2);

            _logRepository.Add(successLog);
            await _dbContext.SaveChangesAsync(cancellationToken);
            await transaction.CommitAsync(cancellationToken);

            _logger.LogInformation(
                "数据管理写操作：{Keyword} {Tables} 影响 {Rows} 行，操作人 {Operator}，备份 {Backup}",
                analysis.PrimaryKeyword, string.Join(",", analysis.Tables), affectedRows,
                request.OperatorCode, backupFile ?? "none");

            return new SqlExecution
            {
                Kind = SqlStatementKind.Dml,
                Keyword = analysis.PrimaryKeyword,
                AffectedRows = affectedRows,
                DurationMs = stopwatch.ElapsedMilliseconds,
                IsScd2Table = isScd2,
                BackupFile = backupFile
            };
        }
        catch (Exception ex)
        {
            await transaction.RollbackAsync(cancellationToken);
            stopwatch.Stop();

            // 失败回滚后 EF 仍可能把成功日志挂在 Added 状态，先摘掉再写失败日志
            if (successLog is not null)
            {
                try { _dbContext.Entry(successLog).State = EntityState.Detached; }
                catch { /* 已分离则忽略 */ }
            }

            _logger.LogError(ex, "数据管理写操作失败：{Sql}", Truncate(request.Sql, DataAdminConstants.MaxSqlLength));

            await WriteLogAsync(BuildLog(
                analysis, request, success: false, affectedRows: 0,
                durationMs: stopwatch.ElapsedMilliseconds, error: Truncate(ex.Message, 900), isScd2: isScd2));

            if (ex is BusinessException)
                throw;

            throw new BusinessException(400, "执行失败：" + ex.Message);
        }
    }

    // ==================== 备份 ====================

    private async Task<string?> BackupAsync(CancellationToken cancellationToken)
    {
        if (!_dbContext.Database.IsSqlite())
            return null;

        var connection = _dbContext.Database.GetDbConnection();
        var dataSource = connection.DataSource;
        if (string.IsNullOrWhiteSpace(dataSource) || dataSource == ":memory:")
            return null;

        var databasePath = Path.GetFullPath(dataSource);
        var directory = Path.Combine(
            Path.GetDirectoryName(databasePath) ?? Directory.GetCurrentDirectory(),
            DataAdminConstants.BackupFolderName);
        Directory.CreateDirectory(directory);

        var fileName = $"{DataAdminConstants.BackupFilePrefix}{DateTime.Now:yyyyMMddHHmmssfff}.db";
        var filePath = Path.Combine(directory, fileName);

        try
        {
            if (connection.State != ConnectionState.Open)
                await connection.OpenAsync(cancellationToken);

            await using var command = connection.CreateCommand();
            command.CommandText = "VACUUM INTO $path";
            command.CommandTimeout = DataAdminConstants.CommandTimeoutSeconds * 2;

            var parameter = command.CreateParameter();
            parameter.ParameterName = "$path";
            parameter.Value = filePath;
            command.Parameters.Add(parameter);

            await command.ExecuteNonQueryAsync(cancellationToken);
        }
        catch (Exception ex)
        {
            throw new BusinessException(500, "写操作前自动备份失败，已取消执行：" + ex.Message);
        }

        CleanupBackups(directory);
        return fileName;
    }

    private static void CleanupBackups(string directory)
    {
        try
        {
            var expired = Directory
                .GetFiles(directory, DataAdminConstants.BackupFilePrefix + "*.db")
                .OrderByDescending(File.GetLastWriteTimeUtc)
                .Skip(DataAdminConstants.MaxBackups)
                .ToList();

            foreach (var file in expired)
                File.Delete(file);
        }
        catch
        {
            // 清理失败不影响主流程
        }
    }

    // ==================== 辅助 ====================

    private async Task<bool> AnyScd2Async(IReadOnlyList<string> tables, CancellationToken cancellationToken)
    {
        foreach (var table in tables)
        {
            if (await _introspector.IsScd2Async(table, cancellationToken))
                return true;
        }

        return false;
    }

    private async Task<DbConnection> OpenAsync(CancellationToken cancellationToken)
    {
        if (!_dbContext.Database.IsSqlite())
            throw new BusinessException(400, "数据管理当前仅支持 SQLite 数据库");

        var connection = _dbContext.Database.GetDbConnection();
        if (connection.State != ConnectionState.Open)
            await connection.OpenAsync(cancellationToken);

        return connection;
    }

    private static DataQueryLog BuildLog(
        SqlAnalysis analysis,
        SqlExecuteRequest request,
        bool success,
        int affectedRows,
        long durationMs,
        string? error,
        bool isScd2) => new()
    {
        OperatorCode = request.OperatorCode,
        OperatorName = request.OperatorName,
        SqlText = Truncate(request.Sql, DataAdminConstants.MaxSqlLength),
        StatementType = analysis.PrimaryKeyword,
        TargetTable = analysis.Tables.Count > 0 ? analysis.Tables[0] : null,
        AffectedRows = affectedRows,
        DurationMs = durationMs,
        Success = success,
        ErrorMessage = error,
        IpAddress = request.IpAddress,
        IsScd2Table = isScd2
    };

    private async Task WriteLogAsync(DataQueryLog log)
    {
        try
        {
            _logRepository.Add(log);
            await _dbContext.SaveChangesAsync();
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "写入数据管理审计日志失败");
        }
    }

    private static string? Truncate(string? value, int maxLength)
        => string.IsNullOrEmpty(value) || value.Length <= maxLength ? value : value[..maxLength];
}
