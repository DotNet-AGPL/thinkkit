package com.thinkkit.sysModule.sysMenu.vo;

import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysMenu.domain.Menu.MenuTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 菜单管理视图对象（与 .NET MenuManageVo 对齐）
 */
@Schema(description = "菜单管理视图对象")
public class MenuManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "菜单（树）")
    public static class MenuVo {

        private String code;
        private String name;
        private String description;
        private String parentCode;
        private String parentName;
        private String ancestors;
        private MenuTypeEnum menuType;
        private Integer sort;
        private String path;
        private Boolean status;
        private String icon;
        private String permission;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
        private String createByCode;
        private String updateByCode;
        private List<MenuVo> children;
        private Boolean hasChildren;

        /**
         * 实体 → 树 VO（parentName / children / hasChildren 由业务回填）
         */
        public static MenuVo from(Menu entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "parentName", ignore = true)
            @Mapping(target = "children", ignore = true)
            @Mapping(target = "hasChildren", ignore = true)
            MenuVo from(Menu entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "菜单列表项")
    public static class ListVo {

        private String code;
        private String name;
        private String description;
        private String parentCode;
        private String parentName;
        private String ancestors;
        private MenuTypeEnum menuType;
        private Integer sort;
        private String path;
        private Boolean status;
        private String icon;
        private String permission;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
        private String createByCode;
        private String updateByCode;

        /**
         * 实体 → 列表 VO（parentName 由业务回填）
         */
        public static ListVo from(Menu entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "parentName", ignore = true)
            ListVo from(Menu entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "导航菜单")
    public static class NavVo {

        private String code;
        private String name;
        private String icon;
        private String path;
        private List<NavVo> children;
    }
}
