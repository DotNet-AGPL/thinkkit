package com.thinkkit.sysModule.sysBiReport.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/** BI 报表查看视图对象（与 .NET BiReportViewVo 对齐） */
@Schema(description = "BI 报表查看视图对象")
public class BiReportViewVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "执行结果")
    public static class ExecuteResultVo implements Serializable {
        private static final long serialVersionUID = 1L;
        private String code;
        private String reportName;
        private List<Map<String, Object>> data;
        private List<ColumnVo> columns;
        private Long total;
        private Integer pageNum;
        private Integer pageSize;
        private Long executionTime;
        private Boolean fromCache;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "列信息")
    public static class ColumnVo implements Serializable {
        private static final long serialVersionUID = 1L;
        private String columnName;
        private String displayName;
        private String dataType;
        private Integer displayOrder;
        private Boolean isDisplay;
        private String dictType;
    }
}
