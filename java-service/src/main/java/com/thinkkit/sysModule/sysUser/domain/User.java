package com.thinkkit.sysModule.sysUser.domain;

import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;

import com.baomidou.mybatisplus.annotation.IEnum;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonValue;
import com.thinkkit.util.MybatisPlusUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;
import java.util.function.Function;

/**
 * 用户实体类
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Schema(description = "用户")
@TableName(value = "sys_user", autoResultMap = true)
public class User extends BaseEntity implements Copyable<User> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public User copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET <c>[Mapper(UseDeepCloning = true)] private static partial class CopyMapper</c>）
     *
     * <p>生成类为 {@code User$CopyMapperImpl}（同包顶层类），故嵌套接口只能是包级私有。</p>
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        User copy(User source);
    }

    /**
     * 用户名/姓名
     */
    @Schema(description = "用户名/姓名")
    @TableField("username")
    private String username;

    /**
     * 密码(BCrypt加密)
     */
    @Schema(description = "密码(BCrypt加密)")
    @TableField("password_hash")
    private String password;

    /**
     * 邮箱
     */
    @Schema(description = "邮箱")
    @TableField("email")
    private String email;

    /**
     * 手机号
     */
    @Schema(description = "手机号")
    @TableField("phone_number")
    private String phone;

    /**
     * 昵称
     */
    @Schema(description = "昵称")
    @TableField("nickname")
    private String nickname;

    /**
     * 性别
     */
    @Schema(description = "性别")
    @TableField("gender")
    private Gender gender = Gender.UNKNOWN;

    /**
     * 最后登录时间
     */
    @Schema(description = "最后登录时间")
    @TableField("last_login_time")
    private LocalDateTime lastLoginTime;

    /**
     * 最后登录IP
     */
    @Schema(description = "最后登录IP")
    @TableField("last_login_ip")
    private String lastLoginIp;

    /**
     * 状态
     */
    @Schema(description = "状态")
    @TableField("status")
    private Status status = Status.ENABLED;

    /**
     * 是否管理员
     */
    @Schema(description = "是否管理员")
    @TableField("is_admin")
    private Boolean isAdmin = false;

    /**
     * 是否初始密码: 0-否, 1-是
     */
    @Schema(description = "是否初始密码: 0-否, 1-是")
    @TableField("is_init_pwd")
    private Boolean isInitPwd = true;

    /**
     * 备注
     */
    @Schema(description = "备注")
    @TableField("remarks")
    private String remarks;

    // ========== 内部枚举定义 ==========

    /**
     * 用户状态枚举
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
     * 性别枚举
     */
    public enum Gender implements IEnum<String> {
        UNKNOWN("UNKNOWN", "未知"),
        MALE("MALE", "男"),
        FEMALE("FEMALE", "女");
        
        private final String value;
        private final String desc;
        
        Gender(String value, String desc) {
            this.value = value;
            this.desc = desc;
        }
        
        @Override
        @JsonValue
        public String getValue() { return value; }
        
        public String getDesc() { return desc; }
        
        public static Gender getByValue(String value) {
            for (var g : values()) {
                if (g.value.equals(value)) return g;
            }
            return null;
        }
    }

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<User, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(User.class, fieldGetter);
    }

    // ========== 辅助方法 ==========

    /**
     * 判断是否为管理员
     * 
     * @return true 如果是管理员，否则 false
     */
    public boolean isAdmin() {
        return Boolean.TRUE.equals(this.isAdmin);
    }
}
