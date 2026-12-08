package com.thinkkit.sysModule.sysRelation.domain;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonValue;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import com.thinkkit.util.MybatisPlusUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.function.Function;

/**
 * 角色-成员关系实体类
 * 用于存储角色与用户、部门、岗位的统一关联关系
 **/
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "角色成员关系")
@TableName(value = "sys_role_member", autoResultMap = true)
public class RoleMember extends BaseEntity implements Copyable<RoleMember> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public RoleMember copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        RoleMember copy(RoleMember source);
    }


    /**
     * 角色编码
     */
    @Schema(description = "角色编码")
    @TableField("role_code")
    private String roleCode;

    /**
     * 成员编码（用户编码/部门编码/岗位编码）
     */
    @Schema(description = "成员编码（用户编码/部门编码/岗位编码）")
    @TableField("member_code")
    private String memberCode;

    /**
     * 成员类型：USER/DEPARTMENT/POST
     */
    @Schema(description = "成员类型：USER/DEPARTMENT/POST")
    @TableField("member_type")
    private MemberTypeEnum memberType;

    /**
     * 角色成员类型枚举
     */
    public enum MemberTypeEnum {
        /**
         * 用户
         */
        USER("USER", "用户"),
        /**
         * 部门
         */
        DEPARTMENT("DEPARTMENT", "部门"),
        /**
         * 岗位
         */
        POST("POST", "岗位");

        @EnumValue
        private final String value;
        private final String desc;

        MemberTypeEnum(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }

        @JsonValue
        public String getValue() {
            return value;
        }

        public String getDesc() {
            return desc;
        }

        public static MemberTypeEnum getByValue(String value) {
            for (var type : MemberTypeEnum.values()) {
                if (type.value.equals(value)) {
                    return type;
                }
            }
            return null;
        }
    }

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<RoleMember, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(RoleMember.class, fieldGetter);
    }
}
