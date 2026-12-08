package com.thinkkit.sysModule.sysBiReport.dto;

import com.thinkkit.sysModule.sysBiReport.domain.BiReport;
import com.thinkkit.sysModule.sysBiReport.domain.BiReport.ReportType;
import com.thinkkit.sysModule.sysBiReport.domain.BiReport.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

import java.io.Serializable;

/** BI 报表管理入参（与 .NET BiReportManageDto 对齐） */
@Schema(description = "BI 报表管理入参")
public class BiReportManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "保存报表")
    public static class SaveDto implements Serializable {
        private static final long serialVersionUID = 1L;
        private String code;
        private String reportName;
        private ReportType reportType;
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
        private Integer sort;
        private Status status;

        /**
         * 入参 → 已有实体（null 覆盖，可清空字段；对齐 .NET 的 DTO <c>ApplyTo</c>）
         */
        public void applyTo(BiReport entity) {
            Mapper.INSTANCE.applyTo(this, entity);
        }

        /**
         * 入参 → 新实体（对齐 .NET 的 DTO <c>ToEntity()</c>）
         */
        public BiReport toEntity() {
            return Mapper.INSTANCE.toEntity(this);
        }

        /**
         * 入参映射器（对齐 .NET <c>[Mapper(RequiredMappingStrategy = Source)] private static partial class Mapper</c>）
         */
        @org.mapstruct.Mapper
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @org.mapstruct.Mapping(target = "id", ignore = true)
            BiReport toEntity(SaveDto dto);

            @org.mapstruct.Mapping(target = "code", ignore = true)
            void applyTo(SaveDto dto, @MappingTarget BiReport entity);
        }
    }
}
