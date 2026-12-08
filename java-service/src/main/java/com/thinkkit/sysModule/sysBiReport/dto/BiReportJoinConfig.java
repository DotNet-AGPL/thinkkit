package com.thinkkit.sysModule.sysBiReport.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;

/**
 * BI报表关联查询配置DTO
 * 用于queryJoins字段的JSON配置
 **/
@Data
@Accessors(chain = true)
@Schema(description = "BI报表关联查询配置")
public class BiReportJoinConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    // ==================== 新格式字段（支持多表关联） ====================

    /**
     * 关联类型: LEFT_JOIN, RIGHT_JOIN, INNER_JOIN
     */
    @Schema(description = "关联类型: LEFT_JOIN, RIGHT_JOIN, INNER_JOIN")
    private String joinType;

    /**
     * 左表名
     */
    @Schema(description = "左表名")
    private String leftTableName;

    /**
     * 右表名
     */
    @Schema(description = "右表名")
    private String rightTableName;

    /**
     * 关联条件列表
     */
    @Schema(description = "关联条件列表")
    private List<JoinCondition> joinConditions;

    /**
     * 右表别名（可选）
     */
    @Schema(description = "右表别名（可选）")
    private String rightTableAlias;

    // ==================== 旧格式字段（兼容） ====================

    /**
     * 关联表名（旧格式兼容）
     */
    @Schema(description = "关联表名（旧格式兼容）")
    private String joinTable;

    /**
     * 关联表别名（旧格式兼容）
     */
    @Schema(description = "关联表别名（旧格式兼容）")
    private String joinAlias;

    /**
     * 关联条件SQL（旧格式兼容）
     */
    @Schema(description = "关联条件SQL（旧格式兼容）")
    private String joinCondition;

    /**
     * 关联表字段配置（旧格式兼容）
     */
    @Schema(description = "关联表字段配置（旧格式兼容）")
    private List<FieldConfig> fields;

    // ==================== 常量定义 ====================

    /**
     * 关联类型常量
     */
    public static final class JoinType {
        public static final String LEFT_JOIN = "LEFT_JOIN";
        public static final String RIGHT_JOIN = "RIGHT_JOIN";
        public static final String INNER_JOIN = "INNER_JOIN";
        // 兼容简写格式
        public static final String LEFT = "LEFT";
        public static final String RIGHT = "RIGHT";
        public static final String INNER = "INNER";
    }

    // ==================== 便捷方法 ====================

    /**
     * 获取实际的右表名
     * 优先使用新格式的rightTableName，其次使用旧格式的joinTable
     *
     * @return 右表名
     */
    public String getRightTableNameActual() {
        if (rightTableName != null && !rightTableName.isEmpty()) {
            return rightTableName;
        }
        return joinTable;
    }

    /**
     * 获取右表别名
     * 优先使用rightTableAlias，其次使用joinAlias，最后使用表名本身
     *
     * @return 右表别名
     */
    public String getRightTableAliasActual() {
        if (rightTableAlias != null && !rightTableAlias.isEmpty()) {
            return rightTableAlias;
        }
        if (joinAlias != null && !joinAlias.isEmpty()) {
            return joinAlias;
        }
        return getRightTableNameActual();
    }

    /**
     * 获取标准化的关联类型SQL关键字
     *
     * @return SQL关联类型，如: LEFT JOIN, INNER JOIN, RIGHT JOIN
     */
    public String getJoinTypeSql() {
        if (joinType == null || joinType.isEmpty()) {
            return "LEFT JOIN";
        }

        switch (joinType.toUpperCase()) {
            case JoinType.LEFT_JOIN:
            case JoinType.LEFT:
                return "LEFT JOIN";
            case JoinType.RIGHT_JOIN:
            case JoinType.RIGHT:
                return "RIGHT JOIN";
            case JoinType.INNER_JOIN:
            case JoinType.INNER:
                return "INNER JOIN";
            default:
                return "LEFT JOIN";
        }
    }

    /**
     * 构建完整的JOIN语句
     *
     * @return JOIN语句，如: LEFT JOIN sys_department ON sys_user.dept_code = sys_department.code
     */
    public String buildJoinSql() {
        var rightTable = getRightTableNameActual();
        var rightAlias = getRightTableAliasActual();
        var joinTypeSql = getJoinTypeSql();

        var sql = new StringBuilder();
        sql.append(joinTypeSql).append(" ").append(rightTable);

        // 如果别名与表名不同，添加别名
        if (!rightAlias.equals(rightTable)) {
            sql.append(" AS ").append(rightAlias);
        }

        sql.append(" ON ");

        // 新格式：使用joinConditions构建条件
        if (joinConditions != null && !joinConditions.isEmpty()) {
            var conditions = joinConditions.stream()
                    .map(c -> c.buildJoinConditionSql(leftTableName, rightTable))
                    .collect(Collectors.joining(" AND "));
            sql.append(conditions);
        }
        // 旧格式：直接使用joinCondition
        else if (joinCondition != null && !joinCondition.isEmpty()) {
            sql.append(joinCondition);
        }
        // 无条件
        else {
            sql.append("1=1");
        }

        return sql.toString();
    }

    /**
     * 是否使用新格式（基于joinConditions）
     *
     * @return 是否新格式
     */
    public boolean isNewFormat() {
        return joinConditions != null && !joinConditions.isEmpty();
    }

    /**
     * BI报表关联查询条件（内部类，仅BiReportJoinConfig使用，封闭变化）
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "BI报表关联查询条件")
    public static class JoinCondition implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 左表列名
         */
        @Schema(description = "左表列名")
        private String leftColumn;

        /**
         * 右表列名
         */
        @Schema(description = "右表列名")
        private String rightColumn;

        /**
         * 操作符: =, !=, >, <, >=, <=
         */
        @Schema(description = "操作符: =, !=, >, <, >=, <=")
        private String operator;

        /**
         * 左表名（可选）
         */
        @Schema(description = "左表名（可选）")
        private String leftTable;

        /**
         * 右表名（可选）
         */
        @Schema(description = "右表名（可选）")
        private String rightTable;

        public String buildJoinConditionSql(String leftTableName, String rightTableName) {
            var leftTable = this.leftTable != null ? this.leftTable : leftTableName;
            var rightTable = this.rightTable != null ? this.rightTable : rightTableName;
            var op = operator != null ? operator : "=";
            return String.format("%s.%s %s %s.%s",
                    leftTable, leftColumn, op, rightTable, rightColumn);
        }
    }

    /**
     * BI报表字段配置（内部类，仅BiReportJoinConfig使用，封闭变化）
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "BI报表字段配置")
    public static class FieldConfig implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 表名
         */
        @Schema(description = "表名")
        private String tableName;

        /**
         * 列名
         */
        @Schema(description = "列名")
        private String columnName;

        /**
         * 列注释
         */
        @Schema(description = "列注释")
        private String columnComment;

        /**
         * 完整表达式
         */
        @Schema(description = "完整表达式")
        private String expression;

        /**
         * 字段名（兼容旧格式）
         */
        @Schema(description = "字段名（兼容旧格式）")
        private String fieldName;

        /**
         * 显示名称
         */
        @Schema(description = "显示名称")
        private String displayName;

        /**
         * 别名
         */
        @Schema(description = "别名")
        private String alias;

        /**
         * 聚合函数: SUM, COUNT, AVG, MAX, MIN, NONE
         */
        @Schema(description = "聚合函数: SUM, COUNT, AVG, MAX, MIN, NONE")
        private String aggregateFunction;

        /**
         * 数据类型
         */
        @Schema(description = "数据类型")
        private String dataType;

        /**
         * 格式化模式
         */
        @Schema(description = "格式化模式")
        private String formatPattern;

        /**
         * 是否显示
         */
        @Schema(description = "是否显示")
        private Boolean isDisplay;

        /**
         * 显示顺序
         */
        @Schema(description = "显示顺序")
        private Integer displayOrder;

        /**
         * 字典类型
         */
        @Schema(description = "字典类型")
        private String dictType;

        /**
         * 是否用于分组
         */
        @Schema(description = "是否用于分组")
        private Boolean isGroupBy;

        /**
         * 是否用于排序
         */
        @Schema(description = "是否用于排序")
        private Boolean isOrderBy;

        /**
         * 排序方式: ASC, DESC
         */
        @Schema(description = "排序方式: ASC, DESC")
        private String orderDirection;

        public String getFieldExpression() {
            if (expression != null && !expression.isEmpty()) {
                return expression;
            }
            if (fieldName != null && !fieldName.isEmpty()) {
                return fieldName;
            }
            if (tableName != null && columnName != null) {
                return tableName + "." + columnName;
            }
            return columnName;
        }
    }
}
