package com.thinkkit.sysModule.sysRole.vo;

import com.thinkkit.sysModule.sysMenu.domain.Menu.MenuTypeEnum;
import com.thinkkit.sysModule.sysPost.domain.Post.Level;
import com.thinkkit.sysModule.sysRole.domain.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色管理视图对象（与 .NET RoleManageVo 对齐）
 */
@Schema(description = "角色管理视图对象")
public class RoleManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "角色详情")
    public static class DetailVo {

        private Long id;
        private String code;
        private String name;
        private String description;
        private Boolean status;
        private String statusName;
        private Integer sort;
        private String homeMenuCode;
        private String homeMenuName;
        private List<String> menuCodes;
        private Integer userCount;
        private Integer departmentCount;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;

        /**
         * 实体 → 详情 VO（statusName / homeMenuName / menuCodes / 统计 由业务回填）
         */
        public static DetailVo from(Role entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @org.mapstruct.Mapping(target = "statusName", ignore = true)
            @org.mapstruct.Mapping(target = "homeMenuName", ignore = true)
            @org.mapstruct.Mapping(target = "menuCodes", ignore = true)
            @org.mapstruct.Mapping(target = "userCount", ignore = true)
            @org.mapstruct.Mapping(target = "departmentCount", ignore = true)
            DetailVo from(Role entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "角色成员-用户")
    public static class UserVo {

        private Long id;
        private String code;
        private String name;
        private String userCode;
        private String username;
        private String nickname;
        private String departmentName;
        private LocalDateTime createTime;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "角色成员-部门")
    public static class DepartmentVo {

        private Long id;
        private String code;
        private String name;
        private String deptCode;
        private String departmentName;
        private String departmentCode;
        private String parentCode;
        private String leaderName;
        private LocalDateTime createTime;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "角色成员-岗位")
    public static class PostVo {

        private Long id;
        private String code;
        private String postCode;
        private String postName;
        private String postCategory;
        private Level postLevel;
        private String postLevelName;
        private String deptCode;
        private String departmentName;
        private LocalDateTime createTime;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "角色关联菜单")
    public static class MenuVo {

        private Long id;
        private String roleCode;
        private String menuCode;
        private String menuName;
        private MenuTypeEnum menuType;
        private String path;
        private String icon;
        private String permission;
        private String parentCode;
        private String parentName;
        private String ancestors;
        private LocalDateTime createTime;
    }
}
