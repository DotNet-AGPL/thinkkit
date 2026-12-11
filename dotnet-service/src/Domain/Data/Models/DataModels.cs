namespace Domain.Data.Models;

/// <summary>表概览（表浏览左树）</summary>
public sealed class TableSummary
{
    /// <summary>表名</summary>
    public string Name { get; set; } = string.Empty;

    /// <summary>中文名/说明（来自实体元数据，可能为空）</summary>
    public string? Comment { get; set; }

    /// <summary>行数</summary>
    public long RowCount { get; set; }

    /// <summary>列数</summary>
    public int ColumnCount { get; set; }

    /// <summary>是否拉链（SCD2）表</summary>
    public bool IsScd2 { get; set; }
}

/// <summary>列信息</summary>
public sealed class TableColumn
{
    /// <summary>列名</summary>
    public string Name { get; set; } = string.Empty;

    /// <summary>数据库类型</summary>
    public string DataType { get; set; } = string.Empty;

    /// <summary>是否非空</summary>
    public bool NotNull { get; set; }

    /// <summary>是否主键</summary>
    public bool IsPrimaryKey { get; set; }

    /// <summary>默认值</summary>
    public string? DefaultValue { get; set; }

    /// <summary>中文名/说明（来自实体元数据，可能为空）</summary>
    public string? Comment { get; set; }

    /// <summary>是否敏感列（结果脱敏）</summary>
    public bool IsSensitive { get; set; }
}

/// <summary>索引信息</summary>
public sealed class TableIndex
{
    /// <summary>索引名</summary>
    public string Name { get; set; } = string.Empty;

    /// <summary>是否唯一索引</summary>
    public bool Unique { get; set; }

    /// <summary>索引列</summary>
    public List<string> Columns { get; set; } = new();
}

/// <summary>表详情（字段 + 索引 + DDL）</summary>
public sealed class TableDetail
{
    /// <summary>表名</summary>
    public string Name { get; set; } = string.Empty;

    /// <summary>中文名/说明</summary>
    public string? Comment { get; set; }

    /// <summary>建表语句</summary>
    public string? Ddl { get; set; }

    /// <summary>是否拉链（SCD2）表</summary>
    public bool IsScd2 { get; set; }

    /// <summary>列</summary>
    public List<TableColumn> Columns { get; set; } = new();

    /// <summary>索引</summary>
    public List<TableIndex> Indexes { get; set; } = new();
}

/// <summary>表数据分页查询条件</summary>
public sealed class TableRowsQuery
{
    /// <summary>表名</summary>
    public string TableName { get; set; } = string.Empty;

    /// <summary>页码（从 1 开始）</summary>
    public int Page { get; set; } = 1;

    /// <summary>每页大小</summary>
    public int Size { get; set; } = DataAdminConstants.PageSizeDefault;

    /// <summary>排序列（必须是真实列名，空则用默认排序）</summary>
    public string? OrderBy { get; set; }

    /// <summary>是否倒序</summary>
    public bool Descending { get; set; } = true;

    /// <summary>关键字（对文本列做 LIKE，参数化）</summary>
    public string? Keyword { get; set; }

    /// <summary>是否包含历史版本（仅拉链表生效）</summary>
    public bool IncludeHistory { get; set; }
}

/// <summary>表数据分页结果</summary>
public sealed class TableRows
{
    /// <summary>表名</summary>
    public string Table { get; set; } = string.Empty;

    /// <summary>列名</summary>
    public List<string> Columns { get; set; } = new();

    /// <summary>行数据</summary>
    public List<Dictionary<string, object?>> Rows { get; set; } = new();

    /// <summary>总行数（与筛选条件一致）</summary>
    public long Total { get; set; }

    /// <summary>当前页码</summary>
    public int Page { get; set; }

    /// <summary>每页大小</summary>
    public int Size { get; set; }

    /// <summary>是否因行数上限被截断</summary>
    public bool Truncated { get; set; }

    /// <summary>耗时（毫秒）</summary>
    public long DurationMs { get; set; }

    /// <summary>是否包含历史版本</summary>
    public bool IncludeHistory { get; set; }
}

/// <summary>SQL 操作台执行请求</summary>
public sealed class SqlExecuteRequest
{
    /// <summary>SQL 语句</summary>
    public string Sql { get; set; } = string.Empty;

    /// <summary>操作人编码</summary>
    public string? OperatorCode { get; set; }

    /// <summary>操作人姓名</summary>
    public string? OperatorName { get; set; }

    /// <summary>客户端 IP</summary>
    public string? IpAddress { get; set; }

    /// <summary>是否允许写操作（/query 端点传 false，/execute 端点传 true）</summary>
    public bool AllowDml { get; set; }
}

/// <summary>SQL 操作台执行结果</summary>
public sealed class SqlExecution
{
    /// <summary>语句类别</summary>
    public SqlStatementKind Kind { get; set; }

    /// <summary>首个关键字</summary>
    public string Keyword { get; set; } = string.Empty;

    /// <summary>结果列</summary>
    public List<string> Columns { get; set; } = new();

    /// <summary>结果行（查询）</summary>
    public List<Dictionary<string, object?>> Rows { get; set; } = new();

    /// <summary>影响行数（写操作）</summary>
    public int AffectedRows { get; set; }

    /// <summary>耗时（毫秒）</summary>
    public long DurationMs { get; set; }

    /// <summary>是否因行数上限被截断</summary>
    public bool Truncated { get; set; }

    /// <summary>是否命中拉链（SCD2）表</summary>
    public bool IsScd2Table { get; set; }

    /// <summary>写前备份文件名（无则空）</summary>
    public string? BackupFile { get; set; }
}
