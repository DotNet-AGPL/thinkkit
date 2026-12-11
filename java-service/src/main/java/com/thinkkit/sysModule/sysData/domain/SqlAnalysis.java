package com.thinkkit.sysModule.sysData.domain;

import java.util.List;

/**
 * SQL 静态分析结果（不执行，仅判定类别与风险）。
 *
 * @param kind           语句类别
 * @param primaryKeyword 首个关键字（大写）
 * @param multiStatement 是否为多语句
 * @param hasWhere       是否包含 WHERE
 * @param tables         涉及的表名（用于拉链表告警）
 * @param blockReason    拒绝原因（kind = BLOCKED 时有值）
 */
public record SqlAnalysis(
        SqlStatementKind kind,
        String primaryKeyword,
        boolean multiStatement,
        boolean hasWhere,
        List<String> tables,
        String blockReason) {

    public SqlAnalysis {
        tables = tables == null ? List.of() : List.copyOf(tables);
    }

    public boolean isBlocked() {
        return kind == SqlStatementKind.BLOCKED;
    }

    public boolean isDml() {
        return kind == SqlStatementKind.DML;
    }
}
