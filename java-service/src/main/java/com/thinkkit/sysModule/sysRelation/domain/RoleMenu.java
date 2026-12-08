package com.thinkkit.sysModule.sysRelation.domain;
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
 * 角色-菜单关系实体类
 * 用于存储角色与菜单的关联关系，定义角色的菜单权限
 **/
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "角色菜单关系")
@TableName(value = "sys_role_menu", autoResultMap = true)
public class RoleMenu extends BaseEntity implements Copyable<RoleMenu> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public RoleMenu copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        RoleMenu copy(RoleMenu source);
    }


    /**
     * 角色编码（唯一标识，用于关联）
     */
    @Schema(description = "角色编码（唯一标识，用于关联）")
    @TableField("role_code")
    private String roleCode;

    /**
     * 菜单编码（唯一标识，用于关联）
     */
    @Schema(description = "菜单编码（唯一标识，用于关联）")
    @TableField("menu_code")
    private String menuCode;

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<RoleMenu, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(RoleMenu.class, fieldGetter);
    }
}
