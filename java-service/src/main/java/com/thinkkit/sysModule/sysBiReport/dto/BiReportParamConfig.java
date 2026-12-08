package com.thinkkit.sysModule.sysBiReport.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * BI报表查询参数配置DTO
 * 用于queryParams字段的JSON配置
 * 
 * 该配置同时用于：
 * 1. 前端显示筛选表单
 * 2. 后端构建SQL WHERE条件
 **/
@Data
@Accessors(chain = true)
@Schema(description = "BI报表查询参数配置")
public class BiReportParamConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 参数键名（用于params传参时的key）
     */
    @Schema(description = "参数键名（用于params传参时的key）")
    private String paramKey;

    /**
     * 参数显示名称
     */
    @Schema(description = "参数显示名称")
    private String paramName;

    /**
     * 参数类型: STRING, NUMBER, DATE, DATETIME, SELECT, MULTI_SELECT
     */
    @Schema(description = "参数类型: STRING, NUMBER, DATE, DATETIME, SELECT, MULTI_SELECT")
    private String paramType;

    /**
     * 是否必填: 0-否, 1-是
     */
    @Schema(description = "是否必填: 0-否, 1-是")
    private Boolean isRequired;

    /**
     * 默认值
     */
    @Schema(description = "默认值")
    private Object defaultValue;

    /**
     * 字典类型（用于下拉选择）
     */
    @Schema(description = "字典类型（用于下拉选择）")
    private String dictType;

    /**
     * 下拉选项JSON（用于静态选项）
     */
    @Schema(description = "下拉选项JSON（用于静态选项）")
    private String selectOptions;

    // ==================== 以下字段用于后端构建SQL WHERE条件 ====================

    /**
     * 关联表名（用于构建WHERE条件）
     */
    @Schema(description = "关联表名（用于构建WHERE条件）")
    private String tableName;

    /**
     * 关联列名（用于构建WHERE条件）
     */
    @Schema(description = "关联列名（用于构建WHERE条件）")
    private String columnName;

    /**
     * 操作符: =, !=, >, <, >=, <=, LIKE, NOT_LIKE, IN, NOT_IN, BETWEEN, IS_NULL, IS_NOT_NULL
     */
    @Schema(description = "操作符: =, !=, >, <, >=, <=, LIKE, NOT_LIKE, IN, NOT_IN, BETWEEN, IS_NULL, IS_NOT_NULL")
    private String operator;

    // ==================== 兼容旧字段（逐步废弃） ====================

    /**
     * 参数显示名称（兼容旧字段，建议使用paramName）
     */
    @Schema(description = "参数显示名称（兼容旧字段，建议使用paramName）", deprecated = true)
    private String displayName;

    /**
     * 是否必填（兼容旧字段，建议使用isRequired）
     */
    @Schema(description = "是否必填（兼容旧字段，建议使用isRequired）", deprecated = true)
    private Boolean required;

    /**
     * 关联字段（兼容旧字段，建议使用columnName）
     */
    @Schema(description = "关联字段（兼容旧字段，建议使用columnName）", deprecated = true)
    private String fieldName;

    /**
     * 下拉选项（兼容旧字段，建议使用selectOptions）
     */
    @Schema(description = "下拉选项（兼容旧字段，建议使用selectOptions）", deprecated = true)
    private java.util.List<Option> options;

    /**
     * 获取参数显示名称（兼容处理）
     */
    public String getDisplayNameOrParamName() {
        if (paramName != null && !paramName.isEmpty()) {
            return paramName;
        }
        return displayName;
    }

    /**
     * 获取是否必填（兼容处理）
     */
    public boolean getIsRequiredValue() {
        if (isRequired != null) {
            return isRequired;
        }
        return required != null && required;
    }

    /**
     * 获取列名（兼容处理）
     */
    public String getColumnNameOrFieldName() {
        if (columnName != null && !columnName.isEmpty()) {
            return columnName;
        }
        return fieldName;
    }

    /**
     * 选项
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "选项")
    public static class Option implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 选项值
         */
        @Schema(description = "选项值")
        private Object value;

        /**
         * 选项标签
         */
        @Schema(description = "选项标签")
        private String label;
    }
}
