package com.thinkkit.sysModule.sysRole.dto;

import org.apache.commons.lang3.StringUtils;
import com.thinkkit.sysModule.sysRole.domain.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色管理入参（与 .NET RoleManageDto 对齐）
 */
@Schema(description = "角色管理入参")
public class RoleManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "创建角色")
    public static class CreateDto {

        private String code;
        private String name;
        private String description;
        private Boolean status;
        private Integer sort;
        private String homeMenuCode;
        private List<String> menuCodes;

        /**
         * 入参 → 已有实体（null 覆盖，可清空字段；对齐 .NET 的 DTO <c>ApplyTo</c>）
         */
        public void applyTo(Role entity) {
            Mapper.INSTANCE.applyTo(this, entity);
        // 对齐 .NET ApplyTo：name 为空不覆盖，sort/status 为 null 保持原值
        if (StringUtils.isNotBlank(name)) {
            entity.setName(name);
        }
        if (sort != null) {
            entity.setSort(sort);
        }
        if (status != null) {
            entity.setStatus(status);
        }
        }

        /**
         * 入参 → 新实体（对齐 .NET 的 DTO <c>ToEntity()</c>）
         */
        public Role toEntity() {
            return Mapper.INSTANCE.toEntity(this);
        }

        /**
         * 入参映射器（对齐 .NET <c>[Mapper(RequiredMappingStrategy = Source)] private static partial class Mapper</c>）
         */
        @org.mapstruct.Mapper
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @org.mapstruct.BeanMapping(ignoreUnmappedSourceProperties = { "menuCodes" })
            @org.mapstruct.Mapping(target = "id", ignore = true)
            Role toEntity(CreateDto dto);

            @org.mapstruct.Mapping(target = "id", ignore = true)
            @org.mapstruct.Mapping(target = "code", ignore = true)
            @org.mapstruct.Mapping(target = "name", ignore = true)
            @org.mapstruct.Mapping(target = "sort", ignore = true)
            @org.mapstruct.Mapping(target = "status", ignore = true)
            void applyTo(CreateDto dto, @MappingTarget Role entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "更新角色")
    public static class UpdateDto {

        private String code;
        private String name;
        private String description;
        private Boolean status;
        private Integer sort;
        private String homeMenuCode;
        private List<String> menuCodes;

        /**
         * 入参 → 已有实体（null 覆盖，可清空字段；对齐 .NET 的 DTO <c>ApplyTo</c>）
         */
        public void applyTo(Role entity) {
            Mapper.INSTANCE.applyTo(this, entity);
        // 对齐 .NET ApplyTo：name 为空不覆盖，sort/status 为 null 保持原值
        if (StringUtils.isNotBlank(name)) {
            entity.setName(name);
        }
        if (sort != null) {
            entity.setSort(sort);
        }
        if (status != null) {
            entity.setStatus(status);
        }
        }

        /**
         * 入参映射器（对齐 .NET <c>[Mapper(RequiredMappingStrategy = Source)] private static partial class Mapper</c>）
         */
        @org.mapstruct.Mapper
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @org.mapstruct.Mapping(target = "id", ignore = true)
            @org.mapstruct.Mapping(target = "code", ignore = true)
            @org.mapstruct.Mapping(target = "name", ignore = true)
            @org.mapstruct.Mapping(target = "sort", ignore = true)
            @org.mapstruct.Mapping(target = "status", ignore = true)
            void applyTo(UpdateDto dto, @MappingTarget Role entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "分配菜单")
    public static class AssignMenusDto {

        private String roleCode;
        private List<String> menuCodes = new ArrayList<>();
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "同步成员")
    public static class SyncMembersDto {

        private String roleCode;
        private CodeChangesDto userCodes = new CodeChangesDto();
        private CodeChangesDto deptCodes = new CodeChangesDto();
        private CodeChangesDto postCodes = new CodeChangesDto();
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "编码变更集合")
    public static class CodeChangesDto {

        private List<String> add = new ArrayList<>();
        private List<String> remove = new ArrayList<>();
    }
}
