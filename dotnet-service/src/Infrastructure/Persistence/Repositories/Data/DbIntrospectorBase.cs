using System.Data.Common;
using System.Diagnostics;
using System.Text;
using Domain.Common;
using Domain.Data;
using Domain.Data.Models;
using Domain.Permission.Aggregates.EntityMetaAggregate;

namespace Infrastructure.Persistence.Repositories.Data;

/// <summary>
/// 表结构/数据读取的公共实现。
/// <para>方言相关部分（表清单、列、索引、DDL、连接）由子类提供；分页查询、行数统计、
/// SCD2 判定、脱敏、实体元数据注释等一律在这里复用，保证 SQLite / PostgreSQL 行为一致。</para>
/// <para>表名/列名都先经存在性校验并做标识符转义，值一律参数化。</para>
/// </summary>
public abstract class DbIntrospectorBase : IDbIntrospector
{
    private readonly IEntityMetaRepository _entityMetaRepository;

    protected DbIntrospectorBase(IEntityMetaRepository entityMetaRepository)
        => _entityMetaRepository = entityMetaRepository;

    // ==================== 方言钩子 ====================

    /// <summary>打开连接（同时校验当前提供程序是否受支持）</summary>
    protected abstract Task<DbConnection> OpenAsync(CancellationToken cancellationToken);

    /// <summary>当前 schema/库下的用户表名（按名称排序）</summary>
    protected abstract Task<List<string>> GetTableNamesAsync(DbConnection connection, CancellationToken cancellationToken);

    /// <summary>取建表语句；表不存在时返回 null（同时充当存在性判断）</summary>
    protected abstract Task<string?> GetTableDdlAsync(DbConnection connection, string tableName, CancellationToken cancellationToken);

    /// <summary>读列信息（主键 / 类型 / 可空 / 默认值）</summary>
    protected abstract Task<List<TableColumn>> ReadColumnsAsync(
        DbConnection connection,
        string tableName,
        Dictionary<string, string?>? comments,
        CancellationToken cancellationToken);

    /// <summary>读索引信息</summary>
    protected abstract Task<List<TableIndex>> ReadIndexesAsync(DbConnection connection, string tableName, CancellationToken cancellationToken);

    /// <summary>表是否存在</summary>
    protected abstract Task<bool> TableExistsAsync(DbConnection connection, string tableName, CancellationToken cancellationToken);

    /// <summary>
    /// 左树行数：默认精确 <c>COUNT(*)</c>；大表统计代价高的方言可覆写为估算。
    /// </summary>
    protected virtual Task<long> CountRowsForSummaryAsync(DbConnection connection, string tableName, CancellationToken cancellationToken)
        => CountRowsAsync(connection, tableName, string.Empty, new List<(string, object)>(), cancellationToken);

    // ==================== 表列表 / 详情 ====================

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
                Comment = comments.TryGetValue(name, out var comment) ? comment : null,
                RowCount = await CountRowsForSummaryAsync(connection, name, cancellationToken),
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
            Comment = comments.TryGetValue(tableName, out var comment) ? comment : null,
            Ddl = ddl,
            IsScd2 = IsScd2(columns),
            Columns = columns,
            Indexes = await ReadIndexesAsync(connection, tableName, cancellationToken)
        };
    }

    // ==================== 表数据分页 ====================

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
                var like = searchable.Select(c => $"CAST({Quote(c)} AS TEXT) LIKE @kw ESCAPE '\\'");
                where.Add("(" + string.Join(" OR ", like) + ")");
                parameters.Add(("@kw", "%" + EscapeLike(query.Keyword.Trim()) + "%"));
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

        sql.Append(" LIMIT @size OFFSET @offset");

        var rows = new List<Dictionary<string, object?>>();
        var resultColumns = new List<string>();

        await using (var command = connection.CreateCommand())
        {
            command.CommandText = sql.ToString();
            command.CommandTimeout = DataAdminConstants.CommandTimeoutSeconds;
            AddParameters(command, parameters);
            AddParameter(command, "@size", size);
            AddParameter(command, "@offset", (page - 1) * size);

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

    // ==================== 公共工具（供子类使用） ====================

    /// <summary>行数统计（可带 WHERE）</summary>
    protected static async Task<long> CountRowsAsync(
        DbConnection connection,
        string tableName,
        string whereSql,
        List<(string Name, object Value)> parameters,
        CancellationToken cancellationToken,
        int? timeoutSeconds = null)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = $"SELECT COUNT(*) FROM {Quote(tableName)}{whereSql}";
        command.CommandTimeout = timeoutSeconds ?? DataAdminConstants.CommandTimeoutSeconds;
        AddParameters(command, parameters);
        var result = await command.ExecuteScalarAsync(cancellationToken);
        return result is null or DBNull ? 0 : Convert.ToInt64(result);
    }

    /// <summary>SQLite / PostgreSQL 通用标识符转义（仅用于已校验存在的表名/列名）</summary>
    protected static string Quote(string identifier)
        => "\"" + identifier.Replace("\"", "\"\"") + "\"";

    protected static void AddParameters(DbCommand command, List<(string Name, object Value)> parameters)
    {
        foreach (var (name, value) in parameters)
            AddParameter(command, name, value);
    }

    protected static void AddParameter(DbCommand command, string name, object value)
    {
        var parameter = command.CreateParameter();
        parameter.ParameterName = name;
        parameter.Value = value;
        command.Parameters.Add(parameter);
    }

    protected static string EscapeLike(string value)
        => value.Replace("\\", "\\\\").Replace("%", "\\%").Replace("_", "\\_");

    /// <summary>拉链表判定：同时存在 <c>uid</c> 与 <c>valid_to</c></summary>
    protected static bool IsScd2(List<TableColumn> columns)
        => columns.Any(c => string.Equals(c.Name, "uid", StringComparison.OrdinalIgnoreCase))
           && columns.Any(c => string.Equals(c.Name, "valid_to", StringComparison.OrdinalIgnoreCase));

    /// <summary>可做关键字 LIKE 的文本列（含 PostgreSQL 的 uuid）</summary>
    protected static bool IsTextColumn(string? dataType)
        => string.IsNullOrWhiteSpace(dataType)
           || dataType.Contains("CHAR", StringComparison.OrdinalIgnoreCase)
           || dataType.Contains("TEXT", StringComparison.OrdinalIgnoreCase)
           || dataType.Contains("CLOB", StringComparison.OrdinalIgnoreCase)
           || dataType.Contains("UUID", StringComparison.OrdinalIgnoreCase);

    /// <summary>读一行并按列名脱敏/截断</summary>
    protected static Dictionary<string, object?> ReadRow(DbDataReader reader)
    {
        var row = new Dictionary<string, object?>(reader.FieldCount, StringComparer.OrdinalIgnoreCase);
        for (var i = 0; i < reader.FieldCount; i++)
        {
            var name = reader.GetName(i);
            row[name] = reader.IsDBNull(i) ? null : DataMasker.Display(name, reader.GetValue(i));
        }

        return row;
    }

    // ==================== 实体元数据（中文名） ====================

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
}
