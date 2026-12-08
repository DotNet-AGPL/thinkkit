package com.thinkkit.sysModule.sysRole.domain;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.thinkkit.util.MybatisPlusUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.function.Function;

/**
 * 角色实体类
 * 支持系统角色和自定义角色，用于 RBAC 权限控制
 **/
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "角色")
@TableName(value = "sys_role", autoResultMap = true)
public class Role extends BaseEntity implements Copyable<Role> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public Role copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        Role copy(Role source);
    }


    /**
     * 名称
     */
    @Schema(description = "名称")
    @TableField("name")
    private String name;

    /**
     * 角色描述
     */
    @Schema(description = "角色描述")
    @TableField("description")
    private String description;

    /**
     * 状态: true-启用, false-禁用
     */
    @Schema(description = "状态: true-启用, false-禁用")
    @TableField("status")
    private Boolean status;

    /**
     * 排序号，数值越小越靠前
     */
    @Schema(description = "排序号，数值越小越靠前")
    @TableField("sort")
    private Integer sort;

    /**
     * 主页菜单编码
     */
    @Schema(description = "主页菜单编码")
    @TableField("home_menu_code")
    private String homeMenuCode;

    /**
     * 生成编码，格式：ROLE + 时间戳 + 自增序列
     */
    @Override
    public String generateCode() {
        return "ROLE" + super.generateCode();
    }

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<Role, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(Role.class, fieldGetter);
    }
}
