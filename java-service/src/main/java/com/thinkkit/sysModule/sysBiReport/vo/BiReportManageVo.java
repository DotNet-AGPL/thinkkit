package com.thinkkit.sysModule.sysBiReport.vo;

import com.thinkkit.sysModule.sysBiReport.domain.BiReport;
import com.thinkkit.sysModule.sysPermission.domain.EntityMeta;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;

/** BI 报表管理视图对象（与 .NET BiReportManageVo 对齐） */
@Schema(description = "BI 报表管理视图对象")
public class BiReportManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "报表")
    public static class ReportVo implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        private Long tenantId;
        private String code;
        private String reportName;
        private com.thinkkit.sysModule.sysBiReport.domain.BiReport.ReportType reportType;
        private String reportIcon;
        private String description;
        private String dataTableName;
        private String tableName;
        private String querySql;
        private String queryFields;
        private String queryJoins;
        private String queryWhere;
        private String queryGroupBy;
        private String queryHaving;
        private String queryOrderBy;
        private String queryParams;
        private Integer queryTimeout;
        private Boolean cacheEnabled;
        private Integer cacheDuration;
        private String displayConfig;
        private String filterConfig;
        private Boolean paginationEnabled;
        private Integer pageSize;
        private Integer maxPageSize;
        private Boolean exportEnabled;
        private String exportFormats;
        private Integer exportMaxRows;
        private Long viewCount;
        private LocalDateTime lastViewTime;
        private Integer sort;
        private com.thinkkit.sysModule.sysBiReport.domain.BiReport.Status status;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
        private String createByCode;
        private String updateByCode;

        /**
         * 实体 → 报表 VO（对齐 .NET 的 <c>ReportVo.From(entity)</c>）
         */
        public static ReportVo from(BiReport entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "tenantId", ignore = true)
            ReportVo from(BiReport entity);
        }
    }
    @Data
    @Accessors(chain = true)
    @Schema(description = "数据源")
    public static class DataSourceVo {
        private Long id;
        private String tableName;
        private String entityName;
        private String entityDesc;

        /**
         * 实体元数据 → 数据源 VO
         */
        public static DataSourceVo from(EntityMeta entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "id", source = "id")
            DataSourceVo from(EntityMeta entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "表字段")
    public static class TableColumnVo {
        private Long id;
        private String tableName;
        private String columnName;
        private String fieldName;
        private String fieldDesc;

        /**
         * 实体元数据 → 表字段 VO
         */
        public static TableColumnVo from(EntityMeta entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            TableColumnVo from(EntityMeta entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "报表统计")
    public static class StatisticsVo {
        private Long totalCount;
        private Long totalResultCount;
        private LocalDateTime avgExecutionTime;
        private Long failCount;
        private Long exportCount;
        private Long todayCount;
        private Long weekCount;
    }
}
