package com.thinkkit.sysModule.sysDept.vo;

import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.sysModule.sysDept.domain.Department.OrgType;
import com.thinkkit.sysModule.sysDept.domain.Department.Status;
import com.thinkkit.sysModule.sysPost.domain.Post;
import com.thinkkit.sysModule.sysPost.domain.Post.Level;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 部门管理视图对象（与 .NET DepartmentManageVo 对齐）
 */
@Schema(description = "部门管理视图对象")
public class DepartmentManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "部门详情（树）")
    public static class DetailVo {

        private String code;
        private String name;
        private String parentCode;
        private String ancestors;
        private Boolean isMasterOrg;
        private OrgType orgType;
        private String orgTypeName;
        private String leaderCode;
        private String leaderName;
        private String phone;
        private String email;
        private String address;
        private Status status;
        private Integer sort;
        private String remark;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
        private List<DetailVo> children;
        private Boolean hasChildren;

        /**
         * 实体 → 详情 VO（orgTypeName / children / hasChildren 由业务回填）
         */
        public static DetailVo from(Department entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "orgTypeName", ignore = true)
            @Mapping(target = "children", ignore = true)
            @Mapping(target = "hasChildren", ignore = true)
            DetailVo from(Department entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "部门列表项")
    public static class ListVo {

        private String code;
        private String name;
        private String parentCode;
        private String ancestors;
        private Boolean isMasterOrg;
        private OrgType orgType;
        private String orgTypeName;
        private String leaderCode;
        private String leaderName;
        private String phone;
        private String email;
        private String address;
        private Status status;
        private Integer sort;
        private String remark;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
        private List<PostVo> posts;

        /**
         * 实体 → 列表 VO（orgTypeName / posts 由业务回填）
         */
        public static ListVo from(Department entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "orgTypeName", ignore = true)
            @Mapping(target = "posts", ignore = true)
            ListVo from(Department entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "部门树节点")
    public static class TreeVo {

        private String code;
        private String name;
        private String parentCode;
        private Boolean isMasterOrg;
        private OrgType orgType;
        private String leaderName;
        private Status status;
        private Integer sort;
        private List<TreeVo> children;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "部门岗位")
    public static class SubPostVo {

        private String deptCode;
        private String name;
        private String code;
        private String category;
        private String level;
        private Integer sort;
        private String status;
        private String remark;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "岗位")
    public static class PostVo {

        private Long id;
        private String deptCode;
        private String departmentName;
        private String departmentCode;
        private String code;
        private String name;
        private String category;
        private String level;
        private String levelName;
        private Integer sort;
        private String status;
        private String remark;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;

        /**
         * 实体 → 岗位 VO（enum→value、部门名称、等级名称由业务回填）
         */
        public static PostVo from(Post entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "departmentName", ignore = true)
            @Mapping(target = "departmentCode", ignore = true)
            @Mapping(target = "level", ignore = true)
            @Mapping(target = "levelName", ignore = true)
            @Mapping(target = "status", ignore = true)
            PostVo from(Post entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "岗位职级")
    public static class PostLevelVo {

        private String level;
        private String name;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "用户选项")
    public static class UserOptionVo {

        private String code;
        private String username;
        private String name;
    }
}
