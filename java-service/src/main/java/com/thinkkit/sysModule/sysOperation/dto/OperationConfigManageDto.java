package com.thinkkit.sysModule.sysOperation.dto;

import com.thinkkit.sysModule.sysOperation.domain.OperationConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

/**
 * 操作记录配置入参（与 .NET OperationConfigManageDto 对齐）
 */
@Data
@Accessors(chain = true)
@Schema(description = "操作记录配置入参")
public class OperationConfigManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "保存操作记录配置")
    public static class ConfigDto {

        private Long id;
        private String tableName;
        private String tableComment;
        private String entityClass;
        private Boolean interceptEnabled;
        private String interceptOperations;
        private String pkColumn;
        private String pkType;
        private String bizKeyColumn;
        private String bizKeyName;
        private String ignoreColumns;
        private String sensitiveColumns;
        private String extConfig;
        private Integer tableSort;
        private String remark;

        /**
         * 入参 → 已有实体（null 覆盖，可清空字段；对齐 .NET 的 DTO <c>ApplyTo</c>）
         */
        public void applyTo(OperationConfig entity) {
            Mapper.INSTANCE.applyTo(this, entity);
        }

        /**
         * 入参 → 新实体（对齐 .NET 的 DTO <c>ToEntity()</c>）
         */
        public OperationConfig toEntity() {
            return Mapper.INSTANCE.toEntity(this);
        }

        /**
         * 入参映射器（对齐 .NET <c>[Mapper(RequiredMappingStrategy = Source)] private static partial class Mapper</c>）
         */
        @org.mapstruct.Mapper
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @org.mapstruct.Mapping(target = "id", ignore = true)
            OperationConfig toEntity(ConfigDto dto);

            @org.mapstruct.Mapping(target = "id", ignore = true)
            void applyTo(ConfigDto dto, @MappingTarget OperationConfig entity);
        }
    }
}
