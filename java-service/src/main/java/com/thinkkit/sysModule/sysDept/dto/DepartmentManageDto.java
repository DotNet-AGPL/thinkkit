package com.thinkkit.sysModule.sysDept.dto;

import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.sysModule.sysDept.domain.Department.OrgType;
import com.thinkkit.sysModule.sysDept.domain.Department.Status;
import com.thinkkit.sysModule.sysPost.domain.Post;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 部门管理入参（与 .NET DepartmentManageDto 对齐：SaveDto / PostDto）
 */
@Schema(description = "部门管理入参")
public class DepartmentManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "保存部门请求")
    public static class SaveDto {

        private Long id;
        private String name;
        private String code;
        private String parentCode;
        private String ancestors;
        private Boolean isMasterOrg;
        private OrgType orgType;
        private String leaderCode;
        private String leaderName;
        private String phone;
        private String email;
        private String address;
        private Status status;
        private Integer sort;
        private String remark;
        private List<PostDto> posts;

        /**
         * 入参 → 新实体（对齐 .NET 的 DTO <c>ToEntity()</c>）
         */
        public Department toEntity() {
            return Mapper.INSTANCE.toEntity(this);
        }

        /**
         * 入参 → 已有实体（null 覆盖，可清空字段；对齐 .NET 的 DTO <c>ApplyTo</c>）
         *
         * <p>与 .NET 一致：只映射普通字段；{@code code}/{@code parentCode}/{@code ancestors} 由领域方法处理，
         * {@code posts} 是子表。</p>
         */
        public void applyTo(Department entity) {
            Mapper.INSTANCE.applyTo(this, entity);
        // 对齐 .NET ApplyTo：可空字段为 null 时保持原值
        if (isMasterOrg != null) {
            entity.setIsMasterOrg(isMasterOrg);
        }
        if (orgType != null) {
            entity.setOrgType(orgType);
        }
        if (status != null) {
            entity.setStatus(status);
        }
        if (sort != null) {
            entity.setSort(sort);
        }
        }

        /**
         * 入参映射器（对齐 .NET <c>[Mapper(RequiredMappingStrategy = Source)] private static partial class Mapper</c>）
         */
        @org.mapstruct.Mapper(
                unmappedSourcePolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @org.mapstruct.BeanMapping(ignoreUnmappedSourceProperties = { "id", "posts" })
            @org.mapstruct.Mapping(target = "id", ignore = true)
            Department toEntity(SaveDto dto);

            @org.mapstruct.BeanMapping(ignoreUnmappedSourceProperties = {
                    "id", "code", "parentCode", "ancestors", "posts",
                    "isMasterOrg", "orgType", "status", "sort" })
            @org.mapstruct.Mapping(target = "code", ignore = true)
            @org.mapstruct.Mapping(target = "parentCode", ignore = true)
            @org.mapstruct.Mapping(target = "ancestors", ignore = true)
            @org.mapstruct.Mapping(target = "isMasterOrg", ignore = true)
            @org.mapstruct.Mapping(target = "orgType", ignore = true)
            @org.mapstruct.Mapping(target = "status", ignore = true)
            @org.mapstruct.Mapping(target = "sort", ignore = true)
            void applyTo(SaveDto dto, @org.mapstruct.MappingTarget Department entity);
        }
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "部门岗位")
    public static class PostDto {

        private Long id;
        private String deptCode;
        private String name;
        private String code;
        private String category;
        private String level;
        private Integer sort;
        private String status;
        private String remark;

        /**
         * 入参 → 新岗位实体（level / status 由业务按枚举 value 回填）
         */
        public Post toEntity() {
            return Mapper.INSTANCE.toEntity(this);
        }

        @org.mapstruct.Mapper(unmappedSourcePolicy = ReportingPolicy.ERROR)
        interface Mapper {

            Mapper INSTANCE = Mappers.getMapper(Mapper.class);

            @org.mapstruct.BeanMapping(ignoreUnmappedSourceProperties = { "id", "level", "status" })
            @org.mapstruct.Mapping(target = "id", ignore = true)
            @org.mapstruct.Mapping(target = "level", ignore = true)
            @org.mapstruct.Mapping(target = "status", ignore = true)
            Post toEntity(PostDto dto);
        }
    }
}
