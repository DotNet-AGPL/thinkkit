namespace Domain.Data;

/// <summary>SQL 语句类别（决定是否需要写权限、是否备份）</summary>
public enum SqlStatementKind
{
    /// <summary>只读查询（SELECT / WITH ... SELECT）</summary>
    Query = 0,

    /// <summary>数据变更（INSERT / UPDATE / DELETE）</summary>
    Dml = 1,

    /// <summary>拒绝执行（DDL、系统语句、多语句、无法识别）</summary>
    Blocked = 2
}
