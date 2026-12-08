package com.thinkkit.sysModule.sysBiReport.vo;

import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory.ExportFormat;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory.QueryResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** BI 查询历史视图对象（与 .NET BiReportHistoryVo 对齐） */
@Schema(description = "BI 查询历史视图对象")
public class BiReportHistoryVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "查询历史")
    public static class LogVo implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String queryUserCode;
        private String queryUserName;
        private String queryParams;
        private Integer resultCount;
        private Integer executionTime;
        private QueryResult queryResult;
        private String errorMessage;
        private Boolean isExport;
        private ExportFormat exportFormat;
        private Integer exportRows;
        private String clientIp;
        private String userAgent;

        /**
         * 实体 → 查询历史 VO（对齐 .NET 的 <c>LogVo.From(entity)</c>）
         */
        public static LogVo from(BiQueryHistory entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            LogVo from(BiQueryHistory entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "查询历史分页")
    public static class PageVo implements Serializable {
        private static final long serialVersionUID = 1L;
        private List<LogVo> records = new ArrayList<>();
        private Long total;
        private Integer size;
        private Integer current;
    }
}
