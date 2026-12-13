using System.Data;
using System.Data.Common;
using System.Globalization;
using Domain.Common;
using Domain.Data;
using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.Repositories.Data;

/// <summary>
/// PostgreSQL 写前备份：把本次语句涉及的表快照到独立 schema
/// <c>data_admin_backup</c>（<c>CREATE TABLE ... AS TABLE ...</c>），每表滚动保留
/// <see cref="DataAdminConstants.MaxBackups"/> 份。
/// <para>PostgreSQL 没有 <c>VACUUM INTO</c> 的等价物，也不适合每次写前 pg_dump 整库；
/// 快照表能精确恢复到写前状态，且无需外部进程与权限。</para>
/// <para>快照在事务外执行，即使后续 DML 回滚也不会丢（便于事后核对）。</para>
/// </summary>
public class PostgresSnapshotBackup : IDataBackupStrategy
{
    /// <summary>快照 schema（与业务表隔离，不进表列表）</summary>
    internal const string BackupSchemaName = "data_admin_backup";

    private const string TimestampFormat = "yyyyMMddHHmmssfff";

    private readonly AppDbContext _dbContext;

    public PostgresSnapshotBackup(AppDbContext dbContext) => _dbContext = dbContext;

    /// <inheritdoc />
    public async Task<string?> BackupAsync(IReadOnlyList<string> tables, CancellationToken cancellationToken = default)
    {
        if (tables.Count == 0)
            return null;

        if (!_dbContext.Database.IsNpgsql())
            return null;

        var connection = _dbContext.Database.GetDbConnection();
        if (connection.State != ConnectionState.Open)
            await connection.OpenAsync(cancellationToken);

        var schema = await ScalarAsync(connection, "SELECT current_schema()", cancellationToken) as string ?? "public";
        await ExecuteAsync(connection, $"CREATE SCHEMA IF NOT EXISTS {Quote(BackupSchemaName)}", cancellationToken);

        var timestamp = DateTime.Now;
        var created = new List<string>();

        try
        {
            foreach (var table in tables.Distinct(StringComparer.OrdinalIgnoreCase))
            {
                if (!await TableExistsAsync(connection, schema, table, cancellationToken))
                    throw new BusinessException(400,
                        $"表 {table} 不存在（不支持 schema 限定名，请使用当前 schema 下的表名），已取消执行");

                var snapshot = BuildSnapshotName(table, timestamp);
                await ExecuteAsync(
                    connection,
                    $"CREATE TABLE {Quote(BackupSchemaName)}.{Quote(snapshot)} AS TABLE {Quote(schema)}.{Quote(table)}",
                    cancellationToken);
                created.Add(snapshot);
            }
        }
        catch (Exception ex)
        {
            // 失败清理已生成的快照，避免残留半套备份
            foreach (var snapshot in created)
            {
                try
                {
                    await ExecuteAsync(connection,
                        $"DROP TABLE IF EXISTS {Quote(BackupSchemaName)}.{Quote(snapshot)}", CancellationToken.None);
                }
                catch
                {
                    // 清理失败不影响原始错误
                }
            }

            if (ex is BusinessException)
                throw;

            throw new BusinessException(500, "写操作前自动备份失败，已取消执行：" + ex.Message);
        }

        foreach (var snapshot in created)
            await CleanupAsync(connection, ParseSnapshotName(snapshot)?.Table ?? snapshot, cancellationToken);

        return string.Join(", ", created.Select(n => $"{BackupSchemaName}.{n}"));
    }

    // ==================== 命名 ====================

    /// <summary>快照表名：<c>{表名}_{yyyyMMddHHmmssfff}</c></summary>
    internal static string BuildSnapshotName(string table, DateTime timestamp)
        => $"{table}_{timestamp.ToString(TimestampFormat, CultureInfo.InvariantCulture)}";

    /// <summary>从快照表名拆回（表名, 时间戳）；不符合命名规则返回 null</summary>
    internal static (string Table, DateTime Timestamp)? ParseSnapshotName(string name)
    {
        var index = name.LastIndexOf('_');
        if (index <= 0 || index >= name.Length - 1)
            return null;

        var suffix = name[(index + 1)..];
        if (suffix.Length != TimestampFormat.Length || !suffix.All(char.IsAsciiDigit))
            return null;

        if (!DateTime.TryParseExact(
                suffix, TimestampFormat, CultureInfo.InvariantCulture, DateTimeStyles.None, out var timestamp))
            return null;

        return (name[..index], timestamp);
    }

    // ==================== 清理 ====================

    private static async Task CleanupAsync(DbConnection connection, string table, CancellationToken cancellationToken)
    {
        var names = new List<string>();
        await using (var command = connection.CreateCommand())
        {
            command.CommandText = """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = @schema
                """;
            AddParameter(command, "@schema", BackupSchemaName);
            await using var reader = await command.ExecuteReaderAsync(cancellationToken);
            while (await reader.ReadAsync(cancellationToken))
                names.Add(reader.GetString(0));
        }

        var expired = names
            .Select(name => (Name: name, Parsed: ParseSnapshotName(name)))
            .Where(x => x.Parsed is not null
                        && string.Equals(x.Parsed.Value.Table, table, StringComparison.OrdinalIgnoreCase))
            .OrderByDescending(x => x.Parsed!.Value.Timestamp)
            .Skip(DataAdminConstants.MaxBackups)
            .Select(x => x.Name)
            .ToList();

        foreach (var name in expired)
            await ExecuteAsync(connection,
                $"DROP TABLE IF EXISTS {Quote(BackupSchemaName)}.{Quote(name)}", cancellationToken);
    }

    // ==================== 辅助 ====================

    private static async Task<bool> TableExistsAsync(
        DbConnection connection,
        string schema,
        string table,
        CancellationToken cancellationToken)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = """
            SELECT 1
            FROM information_schema.tables
            WHERE table_schema = @schema
              AND table_name = @table
              AND table_type = 'BASE TABLE'
            LIMIT 1
            """;
        AddParameter(command, "@schema", schema);
        AddParameter(command, "@table", table);
        return await command.ExecuteScalarAsync(cancellationToken) is not null;
    }

    private static async Task<object?> ScalarAsync(DbConnection connection, string sql, CancellationToken cancellationToken)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = sql;
        return await command.ExecuteScalarAsync(cancellationToken);
    }

    private static async Task ExecuteAsync(DbConnection connection, string sql, CancellationToken cancellationToken)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = sql;
        command.CommandTimeout = DataAdminConstants.CommandTimeoutSeconds * 2;
        await command.ExecuteNonQueryAsync(cancellationToken);
    }

    private static void AddParameter(DbCommand command, string name, object value)
    {
        var parameter = command.CreateParameter();
        parameter.ParameterName = name;
        parameter.Value = value;
        command.Parameters.Add(parameter);
    }

    private static string Quote(string identifier)
        => "\"" + identifier.Replace("\"", "\"\"") + "\"";
}
