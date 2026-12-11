using PolyType;

namespace Application.Data.Vo;

/// <summary>数据管理 - 视图对象</summary>
[GenerateShape]
public partial class DataAdminVo
{
    /// <summary>表概览</summary>
    [GenerateShape]
    public partial class Table
    {
        /// <summary>表名</summary>
        public string Name { get; set; } = string.Empty;

        /// <summary>中文名/说明</summary>
        public string? Comment { get; set; }

        /// <summary>行数</summary>
        public long RowCount { get; set; }

        /// <summary>列数</summary>
        public int ColumnCount { get; set; }

        /// <summary>是否拉链（SCD2）表</summary>
        public bool IsScd2 { get; set; }
    }

    /// <summary>列信息</summary>
    [GenerateShape]
    public partial class Column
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

        /// <summary>中文名/说明</summary>
        public string? Comment { get; set; }

        /// <summary>是否敏感列（结果脱敏）</summary>
        public bool IsSensitive { get; set; }
    }

    /// <summary>索引信息</summary>
    [GenerateShape]
    public partial class Index
    {
        /// <summary>索引名</summary>
        public string Name { get; set; } = string.Empty;

        /// <summary>是否唯一索引</summary>
        public bool Unique { get; set; }

        /// <summary>索引列</summary>
        public List<string> Columns { get; set; } = new();
    }

    /// <summary>表详情</summary>
    [GenerateShape]
    public partial class TableDetail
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
        public List<Column> Columns { get; set; } = new();

        /// <summary>索引</summary>
        public List<Index> Indexes { get; set; } = new();
    }

    /// <summary>表数据分页结果</summary>
    [GenerateShape]
    public partial class TableRows
    {
        /// <summary>表名</summary>
        public string Table { get; set; } = string.Empty;

        /// <summary>列名</summary>
        public List<string> Columns { get; set; } = new();

        /// <summary>行数据（值已转为展示字符串，敏感列已脱敏）</summary>
        public List<Dictionary<string, string?>> Rows { get; set; } = new();

        /// <summary>总行数</summary>
        public long Total { get; set; }

        /// <summary>当前页码</summary>
        public int Page { get; set; }

        /// <summary>每页大小</summary>
        public int Size { get; set; }

        /// <summary>耗时（毫秒）</summary>
        public long DurationMs { get; set; }

        /// <summary>是否包含历史版本</summary>
        public bool IncludeHistory { get; set; }
    }

    /// <summary>SQL 执行结果</summary>
    [GenerateShape]
    public partial class Execute
    {
        /// <summary>语句类别：Query / Dml</summary>
        public string Kind { get; set; } = string.Empty;

        /// <summary>首个关键字</summary>
        public string Keyword { get; set; } = string.Empty;

        /// <summary>结果列</summary>
        public List<string> Columns { get; set; } = new();

        /// <summary>结果行（值已转为展示字符串，敏感列已脱敏）</summary>
        public List<Dictionary<string, string?>> Rows { get; set; } = new();

        /// <summary>影响行数</summary>
        public int AffectedRows { get; set; }

        /// <summary>耗时（毫秒）</summary>
        public long DurationMs { get; set; }

        /// <summary>是否因行数上限被截断</summary>
        public bool Truncated { get; set; }

        /// <summary>是否命中拉链（SCD2）表</summary>
        public bool IsScd2Table { get; set; }

        /// <summary>写前备份文件名</summary>
        public string? BackupFile { get; set; }
    }

    /// <summary>执行历史</summary>
    [GenerateShape]
    public partial class QueryLog
    {
        /// <summary>主键</summary>
        public long Id { get; set; }

        /// <summary>操作人编码</summary>
        public string? OperatorCode { get; set; }

        /// <summary>操作人姓名</summary>
        public string? OperatorName { get; set; }

        /// <summary>SQL 语句</summary>
        public string? SqlText { get; set; }

        /// <summary>语句类型</summary>
        public string? StatementType { get; set; }

        /// <summary>目标表</summary>
        public string? TargetTable { get; set; }

        /// <summary>影响行数</summary>
        public int AffectedRows { get; set; }

        /// <summary>耗时（毫秒）</summary>
        public long DurationMs { get; set; }

        /// <summary>是否成功</summary>
        public bool Success { get; set; }

        /// <summary>失败原因</summary>
        public string? ErrorMessage { get; set; }

        /// <summary>客户端 IP</summary>
        public string? IpAddress { get; set; }

        /// <summary>执行时间</summary>
        public DateTime CreateTime { get; set; }
    }
}
