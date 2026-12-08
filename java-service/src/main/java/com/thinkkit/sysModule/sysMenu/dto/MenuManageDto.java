package com.thinkkit.sysModule.sysMenu.dto;

import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysMenu.domain.Menu.MenuTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

/**
 * 菜单管理入参（与 .NET MenuManageDto 对齐）
 */
@Schema(description = "菜单管理入参")
public class MenuManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "保存菜单请求")
    public static class SaveDto {

        private Long id;
        private String code;
        private String name = "";
        private String description;
        private String parentCode = "";
        private String ancestors;
        private MenuTypeEnum menuType = MenuTypeEnum.MENU;
        private Integer sort;
        private String path;
        private Boolean status;
        private String parentName;
        private String icon;
        private String permission;

        /**
         * 入参 → 新实体（对齐 .NET 的 DTO <c>ToEntity()</c>；id 由数据库生成）
         */
        public Menu toEntity() {
            return Mapper.INSTANCE.toEntity(this);
        }

        /**
         * 入参 → 已有实体（null 覆盖，可清空字段；对齐 .NET 的 DTO <c>ApplyTo</c>）
         */
        public void applyTo(Menu entity) {
            Mapper.INSTANCE.applyTo(this, entity);
            // 对齐 .NET ApplyTo：menuType/sort/status 为 null 时保持原值
            if (menuType != null) {
                entity.setMenuType(menuType);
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
            Menu toEntity(SaveDto dto);

            @org.mapstruct.Mapping(target = "id", ignore = true)
            @org.mapstruct.Mapping(target = "code", ignore = true)
            @org.mapstruct.Mapping(target = "ancestors", ignore = true)
            @org.mapstruct.Mapping(target = "menuType", ignore = true)
            @org.mapstruct.Mapping(target = "sort", ignore = true)
            @org.mapstruct.Mapping(target = "status", ignore = true)
            void applyTo(SaveDto dto, @MappingTarget Menu entity);
        }
    }
}
