package com.thinkkit.sysModule.sysData.domain;

import java.util.Set;

/**
 * 数据管理（表浏览 + SQL 操作台）固定策略。
 * <p>刻意不提供配置开关：写能力只由权限码 {@code sys:data:write} 控制，其余规则一律写死。</p>
 * <p>放开写操作等于开放全库直连，所以单语句、强制 WHERE、写前备份、全量审计、DDL 拒绝都不做开关。</p>
 */
public final class DataAdminConstants {

    private DataAdminConstants() {
    }

    /** 单次查询最大返回行数（超出即截断并提示补 LIMIT/WHERE） */
    public static final int MAX_ROWS = 1000;

    /** 表浏览分页大小上限 */
    public static final int PAGE_SIZE_MAX = 500;

    /** 表浏览默认分页大小 */
    public static final int PAGE_SIZE_DEFAULT = 50;

    /** 单条语句超时（秒） */
    public static final int COMMAND_TIMEOUT_SECONDS = 30;

    /** 写前备份保留份数 */
    public static final int MAX_BACKUPS = 10;

    /** 单元格展示最大长度（BLOB 只显示长度） */
    public static final int MAX_CELL_LENGTH = 200;

    /** 审计日志保存的 SQL 最大长度 */
    public static final int MAX_SQL_LENGTH = 4000;

    /** 备份子目录名（相对数据库文件所在目录） */
    public static final String BACKUP_FOLDER_NAME = "backups";

    /** 备份文件名前缀 */
    public static final String BACKUP_FILE_PREFIX = "data-admin-";

    /** 敏感列掩码 */
    public static final String MASK = "******";

    /**
     * 需要脱敏的列名（比较时忽略大小写与 {@code _} / {@code -}，因此 PasswordHash 与 password_hash 等价）。
     * <p>跨表统一处理——宁可多遮。</p>
     */
    public static final Set<String> MASKED_COLUMNS = Set.of(
            "password", "passwordhash", "apikey", "secret", "token", "securitystamp");
}
