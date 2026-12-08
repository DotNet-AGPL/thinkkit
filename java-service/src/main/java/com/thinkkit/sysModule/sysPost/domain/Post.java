package com.thinkkit.sysModule.sysPost.domain;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.IEnum;
import com.thinkkit.util.MybatisPlusUtils;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.function.Function;

/**
 * 岗位实体类
 * 关联部门表，支持岗位分类和等级管理
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "岗位")
@TableName(value = "sys_post", autoResultMap = true)
public class Post extends BaseEntity implements Copyable<Post> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public Post copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        Post copy(Post source);
    }


    /**
     * 部门编码，关联 sys_department.code
     */
    @Schema(description = "部门编码")
    @TableField("dept_code")
    private String deptCode;

    /**
     * 名称
     */
    @Schema(description = "名称")
    @TableField("name")
    private String name;

    /**
     * 分类（如：管理类、技术类、行政类等）
     */
    @Schema(description = "分类")
    @TableField("category")
    private String category;

    /**
     * 等级：JUNIOR-初级，MIDDLE-中级，SENIOR-高级，EXPERT-资深，MASTER-专家
     */
    @Schema(description = "等级：JUNIOR-初级，MIDDLE-中级，SENIOR-高级，EXPERT-资深，MASTER-专家")
    @TableField("level")
    private Level level;

    /**
     * 显示排序，数值越小越靠前
     */
    @Schema(description = "显示排序")
    @TableField("sort")
    private Integer sort;

    /**
     * 状态：DISABLED-禁用，ENABLED-启用
     */
    @Schema(description = "状态：DISABLED-禁用，ENABLED-启用")
    @TableField("status")
    private Status status;

    /**
     * 备注说明
     */
    @Schema(description = "备注说明")
    /**
     * 岗位状态枚举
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
     * 岗位等级枚举
     */
    public enum Level implements IEnum<String> {
        JUNIOR("JUNIOR", "初级"),
        MIDDLE("MIDDLE", "中级"),
        SENIOR("SENIOR", "高级"),
        EXPERT("EXPERT", "资深"),
        MASTER("MASTER", "专家");
        
        private final String value;
        private final String desc;
        
        Level(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
        
        @Override
        @JsonValue
        public String getValue() { return value; }
        
        public String getDesc() { return desc; }
        
        public static Level getByValue(String value) {
            for (var l : values()) {
                if (l.value.equals(value)) return l;
            }
            return null;
        }
    }

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<Post, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(Post.class, fieldGetter);
    }

    @Override
    public String generateCode() {
        return "POST" + super.generateCode();
    }
}
