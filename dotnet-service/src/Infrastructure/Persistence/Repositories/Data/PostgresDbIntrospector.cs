using System.Data;
using System.Data.Common;
using System.Globalization;
using System.Text;
using Domain.Common;
using Domain.Data;
using Domain.Data.Models;
using Domain.Permission.Aggregates.EntityMetaAggregate;
using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.Repositories.Data;

/// <summary>
/// PostgreSQL 结构读取：<c>information_schema</c> + <c>pg_catalog</c>。
/// <para>PostgreSQL 不保存原始建表语句，DDL 由列/主键/默认值推导（首行有提示，仅供参考）。</para>
/// <para>左树行数对大表降级为 <c>pg_class.reltuples</c> 估算，避免刷个列表跑几十个 COUNT(*)。</para>
/// </summary>
public class PostgresDbIntrospector : DbIntrospectorBase
{
    /// <summary>精确行数超过该秒数即降级为估算</summary>
    private const int SummaryCountTimeoutSeconds = 5;

    private readonly AppDbContext _dbContext;

    public PostgresDbIntrospector(AppDbContext dbContext, IEntityMetaRepository entityMetaRepository)
        : base(entityMetaRepository)
        => _dbContext = dbContext;

    // ==================== 方言钩子 ====================

    protected override async Task<DbConnection> OpenAsync(CancellationToken cancellationToken)
    {
        if (!_dbContext.Database.IsNpgsql())
            throw new BusinessException(400, "数据管理：当前连接的不是 PostgreSQL 数据库");

        var connection = _dbContext.Database.GetDbConnection();
        if (connection.State != ConnectionState.Open)
            await connection.OpenAsync(cancellationToken);

        return connection;
    }

    protected override async Task<List<string>> GetTableNamesAsync(DbConnection connection, CancellationToken cancellationToken)
    {
        var names = new List<string>();
        await using var command = connection.CreateCommand();
        command.CommandText = """
            SELECT table_name
            FROM information_schema.tables
            WHERE table_schema = current_schema()
              AND table_type = 'BASE TABLE'
            ORDER BY table_name
            """;
        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        while (await reader.ReadAsync(cancellationToken))
            names.Add(reader.GetString(0));

        return names;
    }

    protected override async Task<bool> TableExistsAsync(
        DbConnection connection,
        string tableName,
        CancellationToken cancellationToken)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = """
            SELECT 1
            FROM information_schema.tables
            WHERE table_schema = current_schema()
              AND table_name = @name
              AND table_type = 'BASE TABLE'
            LIMIT 1
            """;
        AddParameter(command, "@name", tableName);
        return await command.ExecuteScalarAsync(cancellationToken) is not null;
    }

    protected override async Task<string?> GetTableDdlAsync(
        DbConnection connection,
        string tableName,
        CancellationToken cancellationToken)
    {
        if (!await TableExistsAsync(connection, tableName, cancellationToken))
            return null;

        var schema = await CurrentSchemaAsync(connection, cancellationToken);
        var columns = await ReadColumnsAsync(connection, tableName, null, cancellationToken);
        return BuildDdl(schema, tableName, columns);
    }

    protected override async Task<List<TableColumn>> ReadColumnsAsync(
        DbConnection connection,
        string tableName,
        Dictionary<string, string?>? comments,
        CancellationToken cancellationToken)
    {
        var columns = new List<TableColumn>();
        await using var command = connection.CreateCommand();
        command.CommandText = """
            SELECT c.column_name,
                   CASE
                       WHEN c.data_type = 'ARRAY' THEN c.udt_name
                       WHEN c.character_maximum_length IS NOT NULL
                           THEN c.data_type || '(' || c.character_maximum_length || ')'
                       ELSE c.data_type
                   END AS data_type,
                   c.is_nullable,
                   c.column_default,
                   CASE WHEN pk.column_name IS NULL THEN FALSE ELSE TRUE END AS is_primary_key
            FROM information_schema.columns c
            LEFT JOIN (
                SELECT kcu.column_name
                FROM information_schema.table_constraints tc
                JOIN information_schema.key_column_usage kcu
                  ON kcu.constraint_name = tc.constraint_name
                 AND kcu.table_schema = tc.table_schema
                 AND kcu.table_name = tc.table_name
                WHERE tc.constraint_type = 'PRIMARY KEY'
                  AND tc.table_schema = current_schema()
                  AND tc.table_name = @table
            ) pk ON pk.column_name = c.column_name
            WHERE c.table_schema = current_schema()
              AND c.table_name = @table
            ORDER BY c.ordinal_position
            """;
        AddParameter(command, "@table", tableName);

        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        while (await reader.ReadAsync(cancellationToken))
        {
            var name = reader.GetString(0);
            columns.Add(new TableColumn
            {
                Name = name,
                DataType = reader.IsDBNull(1) ? string.Empty : reader.GetString(1),
                NotNull = !reader.IsDBNull(2) && string.Equals(reader.GetString(2), "NO", StringComparison.OrdinalIgnoreCase),
                DefaultValue = reader.IsDBNull(3) ? null : Convert.ToString(reader.GetValue(3)),
                IsPrimaryKey = !reader.IsDBNull(4) && reader.GetBoolean(4),
                Comment = comments?.GetValueOrDefault(name),
                IsSensitive = DataMasker.IsSensitive(name)
            });
        }

        return columns;
    }

    protected override async Task<List<TableIndex>> ReadIndexesAsync(
        DbConnection connection,
        string tableName,
        CancellationToken cancellationToken)
    {
        var indexes = new List<TableIndex>();
        await using var command = connection.CreateCommand();
        command.CommandText = """
            SELECT i.relname AS index_name,
                   ix.indisunique AS is_unique,
                   COALESCE((
                       SELECT string_agg(a.attname, ',' ORDER BY k.ord)
                       FROM unnest(ix.indkey::smallint[]) WITH ORDINALITY AS k(attnum, ord)
                       JOIN pg_attribute a
                         ON a.attrelid = t.oid
                        AND a.attnum = k.attnum
                   ), '') AS columns
            FROM pg_index ix
            JOIN pg_class t ON t.oid = ix.indrelid
            JOIN pg_class i ON i.oid = ix.indexrelid
            JOIN pg_namespace n ON n.oid = t.relnamespace
            WHERE n.nspname = current_schema()
              AND t.relname = @table
            ORDER BY i.relname
            """;
        AddParameter(command, "@table", tableName);

        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        while (await reader.ReadAsync(cancellationToken))
        {
            var columns = reader.IsDBNull(2)
                ? new List<string>()
                : reader.GetString(2)
                    .Split(',', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries)
                    .ToList();

            indexes.Add(new TableIndex
            {
                Name = reader.GetString(0),
                Unique = !reader.IsDBNull(1) && reader.GetBoolean(1),
                Columns = columns
            });
        }

        return indexes;
    }

    /// <summary>精确 COUNT 超时则降级 reltuples 估算（列表刷新不阻塞）</summary>
    protected override async Task<long> CountRowsForSummaryAsync(
        DbConnection connection,
        string tableName,
        CancellationToken cancellationToken)
    {
        try
        {
            return await CountRowsAsync(
                connection, tableName, string.Empty, new List<(string, object)>(),
                cancellationToken, SummaryCountTimeoutSeconds);
        }
        catch (Exception) when (!cancellationToken.IsCancellationRequested)
        {
            return await EstimateRowCountAsync(connection, tableName, cancellationToken);
        }
    }

    // ==================== 内部实现 ====================

    private static async Task<string> CurrentSchemaAsync(DbConnection connection, CancellationToken cancellationToken)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = "SELECT current_schema()";
        var result = await command.ExecuteScalarAsync(cancellationToken);
        return result is null or DBNull ? "public" : Convert.ToString(result) ?? "public";
    }

    private static async Task<long> EstimateRowCountAsync(
        DbConnection connection,
        string tableName,
        CancellationToken cancellationToken)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = """
            SELECT GREATEST(c.reltuples, 0)::bigint
            FROM pg_class c
            JOIN pg_namespace n ON n.oid = c.relnamespace
            WHERE n.nspname = current_schema()
              AND c.relname = @name
              AND c.relkind IN ('r', 'p')
            """;
        AddParameter(command, "@name", tableName);
        var result = await command.ExecuteScalarAsync(cancellationToken);
        return result is null or DBNull ? 0 : Convert.ToInt64(result, CultureInfo.InvariantCulture);
    }

    /// <summary>由列/主键/默认值推导建表语句（PostgreSQL 无原始 DDL 可读）</summary>
    internal static string BuildDdl(string schema, string tableName, List<TableColumn> columns)
    {
        var builder = new StringBuilder();
        builder.AppendLine("-- 由表结构推导（PostgreSQL 不保存原始建表语句，重建请以此为准前先人工核对）");
        builder.Append("CREATE TABLE ").Append(Quote(schema)).Append('.').Append(Quote(tableName)).AppendLine(" (");

        var lines = new List<string>(columns.Count + 1);
        foreach (var column in columns)
        {
            var line = new StringBuilder("    ").Append(Quote(column.Name)).Append(' ').Append(column.DataType);
            if (column.NotNull)
                line.Append(" NOT NULL");
            if (!string.IsNullOrWhiteSpace(column.DefaultValue))
                line.Append(" DEFAULT ").Append(column.DefaultValue);
            lines.Add(line.ToString());
        }

        var primaryKeys = columns
            .Where(c => c.IsPrimaryKey)
            .Select(c => Quote(c.Name))
            .ToList();
        if (primaryKeys.Count > 0)
            lines.Add("    PRIMARY KEY (" + string.Join(", ", primaryKeys) + ")");

        builder.AppendLine(string.Join(",\n", lines));
        builder.Append(");");
        return builder.ToString();
    }
}
