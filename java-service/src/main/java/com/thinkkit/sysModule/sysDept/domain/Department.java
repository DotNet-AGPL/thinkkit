package com.thinkkit.sysModule.sysDept.domain;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import com.thinkkit.exception.BusinessException;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import com.baomidou.mybatisplus.annotation.IEnum;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonValue;
import com.thinkkit.util.MybatisPlusUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;

/**
 * 部门实体类
 * 支持多层级树形结构，带主组织功能
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "部门")
@TableName(value = "sys_department", autoResultMap = true)
public class Department extends BaseEntity implements Copyable<Department> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public Department copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        Department copy(Department source);
    }


    /**
     * 部门名称
     */
    @Schema(description = "部门名称")
    @TableField("name")
    private String name;

    /**
     * 父部门编码，空字符串表示顶级部门
     */
    @Schema(description = "父部门编码，空字符串表示顶级部门")
    @TableField("parent_code")
    private String parentCode;

    /**
     * 祖级列表（逗号分隔，如：CODE1,CODE2）
     */
    @Schema(description = "code路径（逗号分隔，不含自身）")
    @TableField("ancestors")
    private String ancestors;

    /**
     * 是否为主组织：0-否，1-是
     */
    @Schema(description = "是否为主组织：0-否，1-是")
    @TableField("is_master_org")
    private Boolean isMasterOrg;

    /**
     * 组织类型：COMPANY-公司，DEPARTMENT-部门，GROUP-小组，OTHER-其他
     */
    @Schema(description = "组织类型：COMPANY-公司，DEPARTMENT-部门，GROUP-小组，OTHER-其他")
    @TableField("org_type")
    private OrgType orgType;

    /**
     * 负责人编码
     */
    @Schema(description = "负责人编码")
    @TableField("leader_code")
    private String leaderCode;

    /**
     * 负责人姓名
     */
    @Schema(description = "负责人姓名")
    @TableField("leader_name")
    private String leaderName;

    /**
     * 联系电话
     */
    @Schema(description = "联系电话")
    @TableField("phone")
    private String phone;

    /**
     * 邮箱
     */
    @Schema(description = "邮箱")
    @TableField("email")
    private String email;

    /**
     * 地址
     */
    @Schema(description = "地址")
    @TableField("address")
    private String address;

    /**
     * 状态：DISABLED-禁用，ENABLED-启用
     */
    @Schema(description = "状态：DISABLED-禁用，ENABLED-启用")
    @TableField("status")
    private Status status;

    /**
     * 显示顺序
     */
    @Schema(description = "显示顺序")
    @TableField("sort")
    private Integer sort;

    @Override
    public String generateCode() {
        return "DEPT" + super.generateCode();
    }

    // ========== 领域行为（对齐 .NET Department 的 ChangeParent / SetStatus / MarkMasterOrg） ==========

    /** 祖级路径分隔符 */
    public static final String ANCESTORS_SEPARATOR = ",";

    /**
     * 变更父级：校验不能设为自身/子孙，并派生 {@code ancestors}
     *
     * <p>对齐 .NET <c>Department.ChangeParent(parent)</c>；{@code null} 表示顶级部门。</p>
     */
    public Department changeParent(Department parent) {
        if (parent == null) {
            this.parentCode = "";
            this.ancestors = "";
            return this;
        }
        if (Objects.equals(this.getCode(), parent.getCode())) {
            throw new BusinessException(4007, "不能将自己设为父部门");
        }
        var parentAncestors = parent.getAncestors() == null ? "" : parent.getAncestors();
        // 新父级的祖级路径里出现自己 → 说明把子孙设成了父级
        var isDescendant = Arrays.stream(parentAncestors.split(ANCESTORS_SEPARATOR))
                .filter(s -> !s.isBlank())
                .anyMatch(s -> s.equals(this.getCode()));
        if (isDescendant) {
            throw new BusinessException(4008, "不能将子部门设为父部门");
        }
        this.parentCode = parent.getCode();
        this.ancestors = parentAncestors.isEmpty()
                ? parent.getCode()
                : parentAncestors + ANCESTORS_SEPARATOR + parent.getCode();
        return this;
    }

    /**
     * 变更状态：主组织不能禁用
     *
     * <p>对齐 .NET <c>Department.SetStatus(status)</c>。注意与 Lombok 生成的普通 setter 区分：
     * 映射（MapStruct）走 setter 不受此校验约束，业务变更请显式调用本方法。</p>
     */
    public Department changeStatus(Status status) {
        if (Boolean.TRUE.equals(this.isMasterOrg) && status == Status.DISABLED) {
            throw new BusinessException(4011, "主组织不能禁用");
        }
        this.status = status;
        return this;
    }

    /**
     * 标记/取消主组织
     *
     * <p>对齐 .NET <c>SetMasterOrgAsync/UnsetMasterOrgAsync</c> 中对实体的操作。</p>
     */
    public Department markMasterOrg(boolean master) {
        this.isMasterOrg = master;
        return this;
    }

    // ========== 内部枚举 ==========

    /**
     * 部门状态枚举
     */
    public enum Status implements IEnum<String> {
        ENABLED("ENABLED", "启用"),
        DISABLED("DISABLED", "禁用");
        
        private final String value;
        private final String desc;
        
        Status(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
        
        @Override
        @JsonValue
        public String getValue() { return value; }
        
        public String getDesc() { return desc; }
        
        public static Status getByValue(String value) {
            for (var s : values()) {
                if (s.value.equals(value)) return s;
            }
            return null;
        }
    }

    /**
     * 组织类型枚举
     */
    public enum OrgType implements IEnum<String> {
        COMPANY("COMPANY", "公司"),
        DEPARTMENT("DEPARTMENT", "部门"),
        GROUP("GROUP", "小组"),
        OTHER("OTHER", "其他");
        
        private final String value;
        private final String desc;
        
        OrgType(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
        
        @Override
        @JsonValue
        public String getValue() { return value; }
        
        public String getDesc() { return desc; }
        
        public static OrgType getByValue(String value) {
            for (var o : values()) {
                if (o.value.equals(value)) return o;
            }
            return null;
        }
    }

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<Department, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(Department.class, fieldGetter);
    }
}
