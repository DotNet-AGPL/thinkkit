namespace Domain.Data;

/// <summary>SQL 静态分析结果（不执行，仅判定类别与风险）</summary>
public sealed class SqlAnalysis
{
    /// <summary>语句类别</summary>
    public SqlStatementKind Kind { get; init; }

    /// <summary>首个关键字（大写）</summary>
    public string PrimaryKeyword { get; init; } = string.Empty;

    /// <summary>是否为多语句（分号分隔）</summary>
    public bool IsMultiStatement { get; init; }

    /// <summary>是否包含 WHERE</summary>
    public bool HasWhere { get; init; }

    /// <summary>语句涉及的表名（用于拉链表告警）</summary>
    public IReadOnlyList<string> Tables { get; init; } = Array.Empty<string>();

    /// <summary>拒绝原因（Kind = Blocked 时有值）</summary>
    public string? BlockReason { get; init; }

    /// <summary>是否被拒绝</summary>
    public bool IsBlocked => Kind == SqlStatementKind.Blocked;

    /// <summary>是否写操作</summary>
    public bool IsDml => Kind == SqlStatementKind.Dml;
}
