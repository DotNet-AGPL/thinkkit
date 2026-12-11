package com.thinkkit.sysModule.sysData.domain;

/**
 * SQL 语句类别（决定是否需要写权限、是否备份）。
 */
public enum SqlStatementKind {

    /** 只读查询（SELECT / WITH ... SELECT） */
    QUERY,

    /** 数据变更（INSERT / UPDATE / DELETE） */
    DML,

    /** 拒绝执行（DDL、系统语句、多语句、无法识别） */
    BLOCKED
}
