package com.thinkkit.util.sqlparse;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * SQL解析结果
 * 支持单条和批量操作
 */
@Data
@Builder
public class SqlParseResult {

    /**
     * SQL类型: INSERT, UPDATE, DELETE
     */
    private String sqlType;

    /**
     * 表名
     */
    private String tableName;

    /**
     * 是否是批量操作
     */
    private boolean batchOperation;

    /**
     * 批量操作的数量
     */
    private int batchSize;

    /**
     * 单条操作的信息
     */
    private SingleOperation singleOperation;

    /**
     * 批量操作的信息列表
     */
    private List<SingleOperation> batchOperations;

    /**
     * 原始SQL
     */
    private String originalSql;

    /**
     * 是否需要记录
     */
    public boolean isLoggable() {
        return tableName != null && !tableName.isEmpty() &&
               ("INSERT".equals(sqlType) || "UPDATE".equals(sqlType) || "DELETE".equals(sqlType));
    }

    /**
     * 是否需要查询旧数据（UPDATE和DELETE需要）
     */
    public boolean needOldData() {
        return "UPDATE".equals(sqlType) || "DELETE".equals(sqlType);
    }

    /**
     * 获取所有操作（支持批量和单条统一处理）
     */
    public List<SingleOperation> getAllOperations() {
        if (batchOperation && batchOperations != null) {
            return batchOperations;
        }
        if (singleOperation != null) {
            return List.of(singleOperation);
        }
        return List.of();
    }

    /**
     * 单条操作信息
     */
    @Data
    @Builder
    public static class SingleOperation {

        /**
         * 主键值
         */
        private Object primaryKeyValue;

        /**
         * 主键字段名
         */
        private String primaryKeyColumn;

        /**
         * 业务标识值
         */
        private Object bizKeyValue;

        /**
         * INSERT的列名
         */
        private List<String> columns;

        /**
         * INSERT的值
         */
        private List<Object> values;

        /**
         * UPDATE的SET子句
         */
        private Map<String, Object> setColumns;

        /**
         * WHERE条件
         */
        private String whereClause;

        /**
         * WHERE条件中的条件映射（用于匹配多条记录）
         */
        private Map<String, Object> whereConditions;
    }
}
