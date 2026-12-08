package com.thinkkit.sysModule.sysUser.vo;

import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysUser.domain.User.Gender;
import com.thinkkit.sysModule.sysUser.domain.User.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户管理视图对象（与 .NET UserManageVo 对齐：PageVo / DetailVo / DepartmentVo）
 */
@Schema(description = "用户管理视图对象")
public class UserManageVo {

    /**
     * 分页项
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "用户分页项")
    public static class PageVo {

        private Long id;
        private String code;
        private String username;
        private String email;
        private String phone;
        private String nickname;
        private Gender gender;
        private Status status;
        private Boolean isAdmin;
        private LocalDateTime createTime;
        private String deptCode;
        private String departmentName;
        private String postName;

        /**
         * 实体 → 分页 VO（join 字段由业务回填；对齐 .NET 的 <c>PageVo.From(entity)</c>）
         */
        public static PageVo from(User entity) {
            return Mapper.INSTANCE.from(entity);
        }

        /**
         * 出参映射器（对齐 .NET <c>[Mapper(RequiredMappingStrategy = Target)] private static partial class Mapper</c>）
         */
        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "deptCode", ignore = true)
            @Mapping(target = "departmentName", ignore = true)
            @Mapping(target = "postName", ignore = true)
            PageVo from(User entity);
        }
    }

    /**
     * 用户详情
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "用户详情")
    public static class DetailVo {

        private Long id;
        private String code;
        private String username;
        private String email;
        private String phone;
        private String nickname;
        private Gender gender;
        private Status status;
        private Boolean isAdmin;
        private String lastLoginIp;
        private LocalDateTime lastLoginTime;
        private String remarks;
        private LocalDateTime createTime;
        private List<DepartmentVo> departments;

        /**
         * 实体 → 详情 VO（departments 由业务回填；对齐 .NET 的 <c>DetailVo.From(entity)</c>）
         */
        public static DetailVo from(User entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "departments", ignore = true)
            DetailVo from(User entity);
        }
    }

    /**
     * 用户部门
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "用户部门")
    public static class DepartmentVo {

        private Long id;
        private String userCode;
        private String deptCode;
        private String deptName;
        private String postCode;
        private Boolean isMain;
        private String postName;
        private String directSuperiorCode;
        private String directSuperiorName;
        private Integer sort;
        private String remark;

        /**
         * 是否主部门（供流式筛选使用）
         */
        public boolean isMainDepartment() {
            return Boolean.TRUE.equals(isMain);
        }

        /**
         * 实体 → 部门信息 VO（deptName 由业务按 deptCode 回填）
         */
        public static DepartmentVo from(UserDepartment entity) {
            return Mapper.INSTANCE.from(entity);
        }

        @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @Mapping(target = "deptName", ignore = true)
            @Mapping(target = "directSuperiorName", ignore = true)
            DepartmentVo from(UserDepartment entity);
        }
    }
}
