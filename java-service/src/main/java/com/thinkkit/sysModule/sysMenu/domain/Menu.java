package com.thinkkit.sysModule.sysMenu.domain;

import com.baomidou.mybatisplus.annotation.IEnum;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 菜单实体类
 * 支持多层级树形结构，通过 parentCode 和 ancestors 实现层级关系
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "菜单")
@TableName(value = "sys_menus", autoResultMap = true)
public class Menu extends BaseEntity implements Copyable<Menu> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public Menu copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        Menu copy(Menu source);
    }


    /**
     * 菜单名称
     */
    @Schema(description = "菜单名称")
    @TableField("name")
    private String name;

    /**
     * 菜单描述
     */
    @Schema(description = "菜单描述")
    @TableField("description")
    private String description;

    /**
     * 上级菜单编码，空字符串表示顶级菜单
     */
    @Schema(description = "上级菜单编码")
    @TableField("parent_code")
    private String parentCode = "";

    /**
     * 祖级列表（逗号分隔的代码路径）
     */
    @Schema(description = "祖级列表")
    @TableField("ancestors")
    private String ancestors;

    /**
     * 菜单类型
     */
    @Schema(description = "菜单类型")
    @TableField("menu_type")
    private MenuTypeEnum menuType;

    /**
     * 排序号，数值越小越靠前
     */
    @Schema(description = "排序号")
    @TableField("sort")
    private Integer sort;

    /**
     * 路由路径/链接
     */
    @Schema(description = "路由路径/链接")
    @TableField("path")
    private String path;

    /**
     * 菜单状态：false-禁用，true-启用
     */
    @Schema(description = "菜单状态")
    @TableField("status")
    private Boolean status;

    /**
     * 菜单图标（支持Element Plus图标名称）
     */
    @Schema(description = "菜单图标")
    @TableField("icon")
    private String icon;

    /**
     * 权限标识
     */
    @Schema(description = "权限标识")
    @TableField("permission")
    private String permission;

    // ========== 内部枚举 ==========

    /**
     * 菜单类型枚举
     */
    public enum MenuTypeEnum implements IEnum<String> {
        DIRECTORY("DIRECTORY", "目录"),
        MENU("MENU", "菜单"),
        BUTTON("BUTTON", "按钮");

        private final String value;
        private final String desc;

        MenuTypeEnum(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }

        @Override
        @JsonValue
        public String getValue() {
            return value;
        }

        public String getDesc() {
            return desc;
        }

        /**
         * 根据 value 获取枚举
         */
        public static MenuTypeEnum getByValue(String value) {
            for (var type : values()) {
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
    public static String getTableField(Function<Menu, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(Menu.class, fieldGetter);
    }

    @Override
    public String generateCode() {
        return super.generateCode();
    }
}
