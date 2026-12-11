package com.thinkkit.sysModule.sysData.domain;

import java.util.List;
import java.util.Map;

/**
 * 数据管理读模型（领域层不依赖 Web/VO）。
 */
public final class DataModels {

    private DataModels() {
    }

    /** 表概览（表浏览左树） */
    public record TableSummary(String name, String comment, long rowCount, int columnCount, boolean isScd2) {
    }

    /** 列信息 */
    public record TableColumn(String name, String dataType, boolean notNull, boolean primaryKey,
                              String defaultValue, String comment, boolean sensitive) {
    }

    /** 索引信息 */
    public record TableIndex(String name, boolean unique, List<String> columns) {
        public TableIndex {
            columns = columns == null ? List.of() : List.copyOf(columns);
        }
    }

    /** 表详情（字段 + 索引 + DDL） */
    public record TableDetail(String name, String comment, String ddl, boolean isScd2,
                              List<String> columns, List<TableColumn> columnDetails, List<TableIndex> indexes) {
        public TableDetail {
            columns = columns == null ? List.of() : List.copyOf(columns);
            columnDetails = columnDetails == null ? List.of() : List.copyOf(columnDetails);
            indexes = indexes == null ? List.of() : List.copyOf(indexes);
        }
    }

    /** 表数据分页查询条件 */
    public record TableRowsQuery(String tableName, Integer page, Integer size, String orderBy,
                                 Boolean descending, String keyword, Boolean includeHistory) {

        public int safePage() {
            return page == null || page < 1 ? 1 : page;
        }

        public int safeSize() {
            var value = size == null ? DataAdminConstants.PAGE_SIZE_DEFAULT : size;
            return Math.min(Math.max(value, 1), DataAdminConstants.PAGE_SIZE_MAX);
        }

        public boolean desc() {
            return descending == null || descending;
        }

        public boolean withHistory() {
            return Boolean.TRUE.equals(includeHistory);
        }
    }

    /** 表数据分页结果 */
    public record TableRows(String table, List<String> columns, List<Map<String, String>> rows,
                            long total, int page, int size, long durationMs, boolean includeHistory) {
        public TableRows {
            columns = columns == null ? List.of() : List.copyOf(columns);
            rows = rows == null ? List.of() : List.copyOf(rows);
        }
    }

    /** SQL 操作台执行请求 */
    public record SqlExecuteRequest(String sql, String operatorCode, String operatorName,
                                    String ipAddress, boolean allowDml) {
    }

    /** SQL 操作台执行结果 */
    public record SqlExecution(SqlStatementKind kind, String keyword, List<String> columns,
                               List<Map<String, String>> rows, int affectedRows, long durationMs,
                               boolean truncated, boolean isScd2Table, String backupFile) {
        public SqlExecution {
            columns = columns == null ? List.of() : List.copyOf(columns);
            rows = rows == null ? List.of() : List.copyOf(rows);
        }
    }
}
