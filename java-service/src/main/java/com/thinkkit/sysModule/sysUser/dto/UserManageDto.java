package com.thinkkit.sysModule.sysUser.dto;

import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysUser.domain.User.Gender;
import com.thinkkit.sysModule.sysUser.domain.User.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 用户管理入参（与 .NET UserManageDto 对齐：CreateDto / UpdateDto / ChangePasswordDto / UpdateProfileDto / DepartmentDto）
 */
@Schema(description = "用户管理入参")
public class UserManageDto {

    /**
     * 创建用户
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "创建用户请求")
    public static class CreateDto {

        private String code;
        private String username;
        private String password;
        private String phone;
        private String email;
        private String nickname;
        private Gender gender;
        private Boolean isAdmin = false;
        private String remarks;
        private List<DepartmentDto> departments;

        /**
         * 入参 → 新实体（对齐 .NET 的 DTO <c>ToEntity()</c>）
         */
        public User toEntity() {
            return Mapper.INSTANCE.toEntity(this);
        }

        /**
         * 入参映射器（对齐 .NET <c>[Mapper(RequiredMappingStrategy = Source)] private static partial class Mapper</c>）
         */
        @org.mapstruct.Mapper(unmappedSourcePolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @org.mapstruct.BeanMapping(ignoreUnmappedSourceProperties = { "departments" })
            @org.mapstruct.Mapping(target = "id", ignore = true)
            User toEntity(CreateDto dto);
        }
    }

    /**
     * 更新用户
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "更新用户请求")
    public static class UpdateDto {

        private String code;
        private Long id;
        private String username;
        private String phone;
        private String email;
        private String nickname;
        private Gender gender;
        private Status status;
        private Boolean isAdmin;
        private String remarks;
        private List<DepartmentDto> departments;
    }

    /**
     * 修改密码
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "修改密码请求")
    public static class ChangePasswordDto {

        private String oldPassword;
        private String newPassword;
        private String confirmPassword;
    }

    /**
     * 修改个人资料
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "修改个人资料请求")
    public static class UpdateProfileDto {

        private String remarks;
    }

    /**
     * 用户部门
     */
    @Data
    @Accessors(chain = true)
    @Schema(description = "用户部门项")
    public static class DepartmentDto {

        private Long id;
        private String userCode;
        private String deptCode;
        private String orgCode;
        private String postCode;
        private Boolean isMain;
        private String postName;
        private String directSuperiorCode;
        private Integer sort = 0;
        private String remark;

        /**
         * 入参 → 已有实体（null 覆盖，可清空字段；对齐 .NET 的 DTO <c>ApplyTo</c>）
         */
        public void applyTo(UserDepartment entity) {
            Mapper.INSTANCE.applyTo(this, entity);
        }

        /**
         * 入参 → 新实体（对齐 .NET 的 DTO <c>ToEntity()</c>）
         */
        public UserDepartment toEntity() {
            return Mapper.INSTANCE.toEntity(this);
        }

        /**
         * 入参映射器（对齐 .NET <c>[Mapper(RequiredMappingStrategy = Source)] private static partial class Mapper</c>）
         */
        @org.mapstruct.Mapper
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @org.mapstruct.Mapping(target = "id", ignore = true)
            UserDepartment toEntity(DepartmentDto dto);

            @org.mapstruct.Mapping(target = "id", ignore = true)
            void applyTo(DepartmentDto dto, @MappingTarget UserDepartment entity);
        }
    }
}
