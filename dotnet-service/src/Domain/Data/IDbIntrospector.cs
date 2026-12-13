using Domain.Data.Models;

namespace Domain.Data;

/// <summary>
/// 数据库结构/数据读取（只读，不含任意 SQL）。
/// <para>实现按数据库提供程序区分：SQLite（sqlite_master / PRAGMA）、PostgreSQL（information_schema / pg_catalog）。</para>
/// </summary>
public interface IDbIntrospector
{
    /// <summary>表列表（含行数、列数、拉链标记）</summary>
    Task<List<TableSummary>> GetTablesAsync(CancellationToken cancellationToken = default);

    /// <summary>表详情（列/索引/DDL）</summary>
    Task<TableDetail> GetTableAsync(string tableName, CancellationToken cancellationToken = default);

    /// <summary>分页读取表数据</summary>
    Task<TableRows> QueryRowsAsync(TableRowsQuery query, CancellationToken cancellationToken = default);

    /// <summary>是否拉链（SCD2）表</summary>
    Task<bool> IsScd2Async(string tableName, CancellationToken cancellationToken = default);
}

/// <summary>SQL 操作台执行器</summary>
public interface IDataSqlExecutor
{
    /// <summary>执行一条 SQL（校验 → 备份 → 执行 → 审计）</summary>
    Task<SqlExecution> ExecuteAsync(SqlExecuteRequest request, CancellationToken cancellationToken = default);
}
