using System.Data;
using System.Data.Common;
using System.Diagnostics;
using System.Text;
using Domain.Common;
using Domain.Data;
using Domain.Data.Models;
using Domain.Permission.Aggregates.EntityMetaAggregate;
using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.Repositories.Data;

/// <summary>
/// SQLite 结构/数据读取实现（只读）。
/// <para>所有表名/列名都先经存在性校验并做标识符转义，值一律参数化。</para>
/// <para>其它数据库（PostgreSQL）暂不支持：需要另行实现 <see cref="IDbIntrospector"/>。</para>
/// </summary>
[Scoped(typeof(IDbIntrospector))]
public class DbIntrospector : IDbIntrospector
{
    private readonly AppDbContext _dbContext;
    private readonly IEntityMetaRepository _entityMetaRepository;

    public DbIntrospector(AppDbContext dbContext, IEntityMetaRepository entityMetaRepository)
    {
        _dbContext = dbContext;
        _entityMetaRepository = entityMetaRepository;
    }

    /// <inheritdoc />
    public async Task<List<TableSummary>> GetTablesAsync(CancellationToken cancellationToken = default)
    {
        var connection = await OpenAsync(cancellationToken);
        var names = await GetTableNamesAsync(connection, cancellationToken);
        var comments = await GetTableCommentsAsync(cancellationToken);

        var result = new List<TableSummary>(names.Count);
        foreach (var name in names)
        {
            var columns = await ReadColumnsAsync(connection, name, null, cancellationToken);
            result.Add(new TableSummary
            {
                Name = name,
                Comment = comments.GetValueOrDefault(name),
                RowCount = await CountRowsAsync(connection, name, cancellationToken),
                ColumnCount = columns.Count,
                IsScd2 = IsScd2(columns)
            });
        }

        return result;
    }

    /// <inheritdoc />
    public async Task<TableDetail> GetTableAsync(string tableName, CancellationToken cancellationToken = default)
    {
        var connection = await OpenAsync(cancellationToken);
        var ddl = await GetTableDdlAsync(connection, tableName, cancellationToken)
                  ?? throw new BusinessException(404, $"表 {tableName} 不存在");

        var comments = await GetTableCommentsAsync(cancellationToken);
        var columnComments = await GetColumnCommentsAsync(tableName, cancellationToken);
        var columns = await ReadColumnsAsync(connection, tableName, columnComments, cancellationToken);

        return new TableDetail
        {
            Name = tableName,
            Comment = comments.GetValueOrDefault(tableName),
            Ddl = ddl,
            IsScd2 = IsScd2(columns),
            Columns = columns,
            Indexes = await ReadIndexesAsync(connection, tableName, cancellationToken)
        };
    }

    /// <inheritdoc />
    public async Task<TableRows> QueryRowsAsync(TableRowsQuery query, CancellationToken cancellationToken = default)
    {
        var connection = await OpenAsync(cancellationToken);
        if (!await TableExistsAsync(connection, query.TableName, cancellationToken))
            throw new BusinessException(404, $"表 {query.TableName} 不存在");

        var columnComments = await GetColumnCommentsAsync(query.TableName, cancellationToken);
        var columns = await ReadColumnsAsync(connection, query.TableName, columnComments, cancellationToken);
        var scd2 = IsScd2(columns);

        var page = Math.Max(1, query.Page);
        var size = Math.Clamp(query.Size, 1, DataAdminConstants.PageSizeMax);

        var where = new List<string>();
        var parameters = new List<(string Name, object Value)>();

        // 拉链表默认只看当前版本
        if (scd2 && !query.IncludeHistory)
            where.Add($"{Quote("valid_to")} IS NULL");

        if (!string.IsNullOrWhiteSpace(query.Keyword))
        {
            var searchable = columns
                .Where(c => !c.IsSensitive && IsTextColumn(c.DataType))
                .Select(c => c.Name)
                .ToList();

            if (searchable.Count > 0)
            {
                var like = searchable.Select(c => $"CAST({Quote(c)} AS TEXT) LIKE $kw ESCAPE '\\'");
                where.Add("(" + string.Join(" OR ", like) + ")");
                parameters.Add(("$kw", "%" + EscapeLike(query.Keyword.Trim()) + "%"));
            }
        }

        var whereSql = where.Count > 0 ? " WHERE " + string.Join(" AND ", where) : string.Empty;

        var orderColumn = columns.FirstOrDefault(c =>
                               string.Equals(c.Name, query.OrderBy, StringComparison.OrdinalIgnoreCase))?.Name
                           ?? (columns.Any(c => string.Equals(c.Name, "id", StringComparison.OrdinalIgnoreCase)) ? "id" : columns.FirstOrDefault()?.Name);

        var stopwatch = Stopwatch.StartNew();

        var count = await CountRowsAsync(connection, query.TableName, whereSql, parameters, cancellationToken);

        var sql = new StringBuilder()
            .Append("SELECT * FROM ").Append(Quote(query.TableName))
            .Append(whereSql);

        if (!string.IsNullOrEmpty(orderColumn))
            sql.Append(" ORDER BY ").Append(Quote(orderColumn)).Append(query.Descending ? " DESC" : " ASC");

        sql.Append(" LIMIT $size OFFSET $offset");

        var rows = new List<Dictionary<string, object?>>();
        var resultColumns = new List<string>();

        await using (var command = connection.CreateCommand())
        {
            command.CommandText = sql.ToString();
            command.CommandTimeout = DataAdminConstants.CommandTimeoutSeconds;
            AddParameters(command, parameters);
            AddParameter(command, "$size", size);
            AddParameter(command, "$offset", (page - 1) * size);

            await using var reader = await command.ExecuteReaderAsync(cancellationToken);
            for (var i = 0; i < reader.FieldCount; i++)
                resultColumns.Add(reader.GetName(i));

            while (await reader.ReadAsync(cancellationToken))
                rows.Add(ReadRow(reader));
        }

        stopwatch.Stop();

        return new TableRows
        {
            Table = query.TableName,
            Columns = resultColumns,
            Rows = rows,
            Total = count,
            Page = page,
            Size = size,
            DurationMs = stopwatch.ElapsedMilliseconds,
            IncludeHistory = query.IncludeHistory
        };
    }

    /// <inheritdoc />
    public async Task<bool> IsScd2Async(string tableName, CancellationToken cancellationToken = default)
    {
        var connection = await OpenAsync(cancellationToken);
        if (!await TableExistsAsync(connection, tableName, cancellationToken))
            return false;

        var columns = await ReadColumnsAsync(connection, tableName, null, cancellationToken);
        return IsScd2(columns);
    }

    // ==================== 内部实现 ====================

    private async Task<DbConnection> OpenAsync(CancellationToken cancellationToken)
    {
        if (!_dbContext.Database.IsSqlite())
            throw new BusinessException(400, "数据管理当前仅支持 SQLite 数据库");

        var connection = _dbContext.Database.GetDbConnection();
        if (connection.State != ConnectionState.Open)
            await connection.OpenAsync(cancellationToken);

        return connection;
    }

    private static async Task<List<string>> GetTableNamesAsync(DbConnection connection, CancellationToken cancellationToken)
    {
        var names = new List<string>();
        await using var command = connection.CreateCommand();
        command.CommandText = "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name";
        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        while (await reader.ReadAsync(cancellationToken))
            names.Add(reader.GetString(0));

        return names;
    }

    private static async Task<bool> TableExistsAsync(DbConnection connection, string tableName, CancellationToken cancellationToken)
        => await GetTableDdlAsync(connection, tableName, cancellationToken) is not null;

    private static async Task<string?> GetTableDdlAsync(DbConnection connection, string tableName, CancellationToken cancellationToken)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = $name";
        AddParameter(command, "$name", tableName);
        var result = await command.ExecuteScalarAsync(cancellationToken);
        return result is null or DBNull ? null : Convert.ToString(result);
    }

    private static async Task<long> CountRowsAsync(DbConnection connection, string tableName, CancellationToken cancellationToken)
        => await CountRowsAsync(connection, tableName, string.Empty, new List<(string, object)>(), cancellationToken);

    private static async Task<long> CountRowsAsync(
        DbConnection connection,
        string tableName,
        string whereSql,
        List<(string Name, object Value)> parameters,
        CancellationToken cancellationToken)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = $"SELECT COUNT(*) FROM {Quote(tableName)}{whereSql}";
        command.CommandTimeout = DataAdminConstants.CommandTimeoutSeconds;
        AddParameters(command, parameters);
        var result = await command.ExecuteScalarAsync(cancellationToken);
        return result is null or DBNull ? 0 : Convert.ToInt64(result);
    }

    private static async Task<List<TableColumn>> ReadColumnsAsync(
        DbConnection connection,
        string tableName,
        Dictionary<string, string?>? comments,
        CancellationToken cancellationToken)
    {
        var columns = new List<TableColumn>();
        await using var command = connection.CreateCommand();
        command.CommandText = $"PRAGMA table_info({Quote(tableName)})";
        await using var reader = await command.ExecuteReaderAsync(cancellationToken);

        while (await reader.ReadAsync(cancellationToken))
        {
            var name = reader.GetString(1);
            columns.Add(new TableColumn
            {
                Name = name,
                DataType = reader.IsDBNull(2) ? string.Empty : reader.GetString(2),
                NotNull = !reader.IsDBNull(3) && reader.GetInt32(3) == 1,
                DefaultValue = reader.IsDBNull(4) ? null : Convert.ToString(reader.GetValue(4)),
                IsPrimaryKey = !reader.IsDBNull(5) && reader.GetInt32(5) > 0,
                Comment = comments?.GetValueOrDefault(name),
                IsSensitive = DataMasker.IsSensitive(name)
            });
        }

        return columns;
    }

    private static async Task<List<TableIndex>> ReadIndexesAsync(
        DbConnection connection,
        string tableName,
        CancellationToken cancellationToken)
    {
        var indexes = new List<TableIndex>();

        var indexNames = new List<(string Name, bool Unique)>();
        await using (var command = connection.CreateCommand())
        {
            command.CommandText = $"PRAGMA index_list({Quote(tableName)})";
            await using var reader = await command.ExecuteReaderAsync(cancellationToken);
            while (await reader.ReadAsync(cancellationToken))
            {
                var name = reader.GetString(1);
                var unique = !reader.IsDBNull(2) && reader.GetInt32(2) == 1;
                indexNames.Add((name, unique));
            }
        }

        foreach (var (name, unique) in indexNames)
        {
            var columns = new List<string>();
            await using var command = connection.CreateCommand();
            command.CommandText = $"PRAGMA index_info({Quote(name)})";
            await using var reader = await command.ExecuteReaderAsync(cancellationToken);
            while (await reader.ReadAsync(cancellationToken))
            {
                if (!reader.IsDBNull(2))
                    columns.Add(reader.GetString(2));
            }

            indexes.Add(new TableIndex { Name = name, Unique = unique, Columns = columns });
        }

        return indexes;
    }

    private async Task<Dictionary<string, string>> GetTableCommentsAsync(CancellationToken cancellationToken)
    {
        var metas = await _entityMetaRepository.GetAllAsync();
        return metas
            .Where(m => !string.IsNullOrWhiteSpace(m.TableName))
            .GroupBy(m => m.TableName!, StringComparer.OrdinalIgnoreCase)
            .ToDictionary(
                g => g.Key,
                g => g.Select(m => m.EntityDesc).FirstOrDefault(d => !string.IsNullOrWhiteSpace(d)) ?? string.Empty,
                StringComparer.OrdinalIgnoreCase);
    }

    private async Task<Dictionary<string, string?>> GetColumnCommentsAsync(string tableName, CancellationToken cancellationToken)
    {
        var metas = await _entityMetaRepository.GetByTableNameAsync(tableName);
        return metas
            .Where(m => !string.IsNullOrWhiteSpace(m.ColumnName))
            .GroupBy(m => m.ColumnName!, StringComparer.OrdinalIgnoreCase)
            .ToDictionary(
                g => g.Key,
                g => g.Select(m => m.FieldDesc).FirstOrDefault(d => !string.IsNullOrWhiteSpace(d)),
                StringComparer.OrdinalIgnoreCase);
    }

    private static bool IsScd2(List<TableColumn> columns)
        => columns.Any(c => string.Equals(c.Name, "uid", StringComparison.OrdinalIgnoreCase))
           && columns.Any(c => string.Equals(c.Name, "valid_to", StringComparison.OrdinalIgnoreCase));

    private static bool IsTextColumn(string? dataType)
        => string.IsNullOrWhiteSpace(dataType)
           || dataType.Contains("CHAR", StringComparison.OrdinalIgnoreCase)
           || dataType.Contains("TEXT", StringComparison.OrdinalIgnoreCase)
           || dataType.Contains("CLOB", StringComparison.OrdinalIgnoreCase);

    private static Dictionary<string, object?> ReadRow(DbDataReader reader)
    {
        var row = new Dictionary<string, object?>(reader.FieldCount, StringComparer.OrdinalIgnoreCase);
        for (var i = 0; i < reader.FieldCount; i++)
        {
            var name = reader.GetName(i);
            row[name] = reader.IsDBNull(i) ? null : DataMasker.Display(name, reader.GetValue(i));
        }

        return row;
    }

    private static void AddParameters(DbCommand command, List<(string Name, object Value)> parameters)
    {
        foreach (var (name, value) in parameters)
            AddParameter(command, name, value);
    }

    private static void AddParameter(DbCommand command, string name, object value)
    {
        var parameter = command.CreateParameter();
        parameter.ParameterName = name;
        parameter.Value = value;
        command.Parameters.Add(parameter);
    }

    private static string EscapeLike(string value)
        => value.Replace("\\", "\\\\").Replace("%", "\\%").Replace("_", "\\_");

    /// <summary>SQLite 标识符转义（仅用于已校验存在的表名/列名）</summary>
    private static string Quote(string identifier)
        => "\"" + identifier.Replace("\"", "\"\"") + "\"";
}
