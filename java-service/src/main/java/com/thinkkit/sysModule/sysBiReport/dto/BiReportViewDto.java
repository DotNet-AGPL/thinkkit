package com.thinkkit.sysModule.sysBiReport.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/** BI 报表查看入参（与 .NET BiReportViewDto 对齐） */
@Schema(description = "BI 报表查看入参")
public class BiReportViewDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "执行报表查询")
    public static class ExecuteDto implements Serializable {
        private static final long serialVersionUID = 1L;
        private String code;
        private Map<String, Object> params;
        private List<SortDto> sortConfigs;
        private List<FilterConfig> filterConfigs;
        private Integer pageNum;
        private Integer pageSize;
        private Boolean isExport;
        private String exportFormat;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "排序配置")
    public static class SortDto implements Serializable {
        private static final long serialVersionUID = 1L;
        private String fieldName;
        private String fieldAlias;
        private String orderDirection;
        private Integer priority;
        private Boolean nullsLast;

        /**
         * 生成 ORDER BY 片段
         */
        public String toOrderByClause() {
            if (fieldName == null || fieldName.isBlank()) {
                return null;
            }
            var direction = "DESC".equalsIgnoreCase(orderDirection) ? "DESC" : "ASC";
            var column = (fieldAlias != null && !fieldAlias.isBlank()) ? fieldAlias : fieldName;
            return column + " " + direction;
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "过滤配置")
    public static class FilterConfig implements Serializable {
        private static final long serialVersionUID = 1L;
        private String tableName;
        private String columnName;
        private String columnComment;
        private String operator;
        private String expression;
        private String valueType;
        private String paramKey;
        private String paramName;
        private String paramType;
        private Boolean isRequired;
        private String value;
    }
}
