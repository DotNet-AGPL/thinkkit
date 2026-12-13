using System.Data;
using System.Data.Common;
using Domain.Common;
using Domain.Data;
using Domain.Data.Models;
using Domain.Permission.Aggregates.EntityMetaAggregate;
using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.Repositories.Data;

/// <summary>
/// SQLite 结构读取：<c>sqlite_master</c> 取表与 DDL，<c>PRAGMA</c> 取列/索引。
/// <para>公共的分页查询、脱敏、SCD2 判定见 <see cref="DbIntrospectorBase"/>。</para>
/// </summary>
public class SqliteDbIntrospector : DbIntrospectorBase
{
    private readonly AppDbContext _dbContext;

    public SqliteDbIntrospector(AppDbContext dbContext, IEntityMetaRepository entityMetaRepository)
        : base(entityMetaRepository)
        => _dbContext = dbContext;

    // ==================== 方言钩子 ====================

    protected override async Task<DbConnection> OpenAsync(CancellationToken cancellationToken)
    {
        if (!_dbContext.Database.IsSqlite())
            throw new BusinessException(400, "数据管理：当前连接的不是 SQLite 数据库");

        var connection = _dbContext.Database.GetDbConnection();
        if (connection.State != ConnectionState.Open)
            await connection.OpenAsync(cancellationToken);

        return connection;
    }

    protected override async Task<List<string>> GetTableNamesAsync(DbConnection connection, CancellationToken cancellationToken)
    {
        var names = new List<string>();
        await using var command = connection.CreateCommand();
        command.CommandText = "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name";
        await using var reader = await command.ExecuteReaderAsync(cancellationToken);
        while (await reader.ReadAsync(cancellationToken))
            names.Add(reader.GetString(0));

        return names;
    }

    protected override async Task<bool> TableExistsAsync(
        DbConnection connection,
        string tableName,
        CancellationToken cancellationToken)
        => await GetTableDdlAsync(connection, tableName, cancellationToken) is not null;

    protected override async Task<string?> GetTableDdlAsync(
        DbConnection connection,
        string tableName,
        CancellationToken cancellationToken)
    {
        await using var command = connection.CreateCommand();
        command.CommandText = "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = @name";
        AddParameter(command, "@name", tableName);
        var result = await command.ExecuteScalarAsync(cancellationToken);
        return result is null or DBNull ? null : Convert.ToString(result);
    }

    protected override async Task<List<TableColumn>> ReadColumnsAsync(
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

    protected override async Task<List<TableIndex>> ReadIndexesAsync(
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
}
