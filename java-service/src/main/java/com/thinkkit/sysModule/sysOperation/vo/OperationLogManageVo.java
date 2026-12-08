package com.thinkkit.sysModule.sysOperation.vo;

import com.thinkkit.sysModule.sysOperation.domain.OperationLog;
import com.thinkkit.sysModule.sysOperation.domain.OperationLogDetail;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作记录视图对象（与 .NET OperationLogManageVo 对齐）
 */
@Schema(description = "操作记录视图对象")
public class OperationLogManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "操作记录")
    public static class LogVo {
        private Long id;
        private String code;
        private String operationType;
        private String operationDesc;
        private String targetTable;
        private String targetRecordId;
        private String targetRecordName;
        private String requestMethod;
        private String requestUrl;
        private String requestParams;
        private String requestBody;
        private Integer responseCode;
        private String responseMsg;
        private Long executionTime;
        private String ipAddress;
        private String location;
        private String userAgent;
        private String operatorCode;
        private String operatorName;
        private String operatorDeptCode;
        private String operatorDeptName;
        private Integer changeCount;
        private String configTableName;
        private String sqlStatement;
        private String sqlType;
        private LocalDateTime createTime;

        /**
         * 实体 → 操作日志 VO（对齐 .NET 的 <c>LogVo.From(entity)</c>）
         */
        public static LogVo from(OperationLog entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "operatorDeptCode", ignore = true)
            LogVo from(OperationLog entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "变更明细")
    public static class DetailVo {
        private Long id;
        private Long operationLogId;
        private String tableName;
        private String recordId;
        private String fieldName;
        private String fieldDesc;
        private String oldValue;
        private String newValue;
        private Integer changeType;
        private String columnName;
        private String displayName;
        private String oldValueDisplay;
        private String newValueDisplay;
        private LocalDateTime createTime;

        /**
         * 实体 → 变更详情 VO（显示名/显示值由业务回填）
         */
        public static DetailVo from(OperationLogDetail entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "displayName", ignore = true)
            @Mapping(target = "oldValueDisplay", ignore = true)
            @Mapping(target = "newValueDisplay", ignore = true)
            DetailVo from(OperationLogDetail entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "操作记录详情")
    public static class DetailResponseVo {
        private LogVo operationLog;
        private List<DetailVo> changeDetails = new ArrayList<>();
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "操作类型选项")
    public static class TypeOptionVo {
        private String value;
        private String label;
    }
}
