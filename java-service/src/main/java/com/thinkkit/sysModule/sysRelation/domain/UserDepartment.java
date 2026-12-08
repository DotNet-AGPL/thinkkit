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
 * 用户部门关系实体类
 * 支持一个用户任职多个部门（1:N关系）
 **/
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "用户部门关系")
@TableName(value = "sys_user_department", autoResultMap = true)
public class UserDepartment extends BaseEntity implements Copyable<UserDepartment> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public UserDepartment copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        UserDepartment copy(UserDepartment source);
    }


    /**
     * 用户编码
     */
    @Schema(description = "用户编码")
    @TableField("user_code")
    private String userCode;

    /**
     * 部门编码
     */
    @Schema(description = "部门编码")
    @TableField("dept_code")
    private String deptCode;

    /**
     * 组织编码（主组织）
     */
    @Schema(description = "组织编码（主组织）")
    @TableField("org_code")
    private String orgCode;

    /**
     * 岗位编码
     */
    @Schema(description = "岗位编码")
    @TableField("post_code")
    private String postCode;

    /**
     * 是否主部门: 0-否, 1-是（一个用户只能有一个主部门）
     */
    @Schema(description = "是否主部门: 0-否, 1-是（一个用户只能有一个主部门）")
    @TableField("is_main")
    private Boolean isMain;

    /**
     * 在该部门的岗位名称
     */
    @Schema(description = "在该部门的岗位名称")
    @TableField("post_name")
    private String postName;

    /**
     * 直属上级编码（该部门维度，上级的用户编码）
     */
    @Schema(description = "直属上级编码")
    @TableField("direct_superior_code")
    private String directSuperiorCode;

    /**
     * 排序号，数值越小越靠前
     */
    @Schema(description = "排序号，数值越小越靠前")
    @TableField("sort")
    private Integer sort;

    /**
     * 判断是否是主部门
     * 
     * @return true-是主部门，false-非主部门
     */
    public boolean isMainDepartment() {
        return isMain != null && isMain;
    }

    /**
     * 设置为主部门
     */
    public void setAsMainDepartment() {
        this.isMain = true;
    }

    /**
     * 设置为非主部门
     */
    public void setAsNonMainDepartment() {
        this.isMain = false;
    }

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<UserDepartment, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(UserDepartment.class, fieldGetter);
    }
}
