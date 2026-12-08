package com.thinkkit.sysModule.sysOperation.domain;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.IEnum;
import com.fasterxml.jackson.annotation.JsonValue;
import com.thinkkit.util.MybatisPlusUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.function.Function;

/**
 * 用户登录历史实体类
 * 记录用户每次登录的详细信息，包括登录时间、IP地址、浏览器信息等
 **/
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "用户登录历史")
@TableName(value = "sys_user_login_history", autoResultMap = true)
public class UserLoginHistory extends BaseEntity implements Copyable<UserLoginHistory> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public UserLoginHistory copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        UserLoginHistory copy(UserLoginHistory source);
    }


    /**
     * 用户编码
     */
    @Schema(description = "用户编码")
    @TableField("user_code")
    private String userCode;

    /**
     * 用户名
     */
    @Schema(description = "用户名")
    @TableField("username")
    private String username;

    /**
     * 手机号
     */
    @Schema(description = "手机号")
    @TableField("phone")
    private String phone;

    /**
     * 登录时间
     */
    @Schema(description = "登录时间")
    @TableField("login_time")
    private LocalDateTime loginTime;

    /**
     * 登录IP
     */
    @Schema(description = "登录IP")
    @TableField("ip_address")
    private String loginIp;

    /**
     * 登录地点
     */
    @Schema(description = "登录地点")
    @TableField("location")
    private String loginLocation;

    /**
     * 浏览器
     */
    @Schema(description = "浏览器")
    @TableField("browser")
    private String browser;

    /**
     * 浏览器版本
     */
    @Schema(description = "浏览器版本")
    @TableField("browser_version")
    private String browserVersion;

    /**
     * 操作系统（兼容 .NET os 列）
     */
    @Schema(description = "操作系统")
    @TableField("os")
    private String os;

    /**
     * 操作系统
     */
    @Schema(description = "操作系统")
    @TableField("operating_system")
    private String operatingSystem;

    /**
     * 设备类型
     */
    @Schema(description = "设备类型")
    @TableField("device_type")
    private DeviceType deviceType;

    /**
     * 登录状态
     */
    @Schema(description = "登录状态")
    @TableField("login_status")
    private LoginStatus loginStatus;

    /**
     * 失败原因
     */
    @Schema(description = "失败原因")
    @TableField("fail_reason")
    private String failReason;

    /**
     * 登出时间
     */
    @Schema(description = "登出时间")
    @TableField("logout_time")
    private LocalDateTime logoutTime;

    /**
     * Token标识
     */
    @Schema(description = "Token标识")
    @TableField("token_id")
    private String tokenId;

    /**
     * User-Agent
     */
    @Schema(description = "User-Agent")
    @TableField("user_agent")
    private String userAgent;

    /**
     * 最后访问时间
     */
    @Schema(description = "最后访问时间")
    @TableField("last_access_time")
    private LocalDateTime lastAccessTime;

    /**
     * Token过期时间
     */
    @Schema(description = "Token过期时间")
    @TableField("token_expire_time")
    private LocalDateTime tokenExpireTime;

    // ==================== 内部枚举 ====================

    /**
     * 登录状态枚举
     */
    public enum LoginStatus implements IEnum<String> {
        SUCCESS("SUCCESS", "成功"),
        FAILED("FAILED", "失败");

        private final String value;
        private final String desc;

        LoginStatus(String value, String desc) {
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

        public static LoginStatus getByValue(String value) {
            for (var l : values()) {
                if (l.value.equals(value)) {
                    return l;
                }
            }
            return null;
        }
    }

    /**
     * 设备类型枚举
     */
    public enum DeviceType implements IEnum<String> {
        PC("PC", "电脑"),
        MOBILE("MOBILE", "手机"),
        TABLET("TABLET", "平板"),
        MINI_PROGRAM("MINI_PROGRAM", "小程序"),
        APP("APP", "应用");

        private final String value;
        private final String desc;

        DeviceType(String value, String desc) {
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

        public static DeviceType getByValue(String value) {
            for (var d : values()) {
                if (d.value.equals(value)) {
                    return d;
                }
            }
            return null;
        }
    }

    // ==================== 业务方法 ====================

    /**
     * 创建成功的登录记录
     *
     * @param userCode   用户ID
     * @param username 用户名
     * @param phone    手机号
     * @return 登录历史记录
     */
    public static UserLoginHistory success(String userCode, String username, String phone) {
        var history = new UserLoginHistory();
        history.setUserCode(userCode);
        history.setUsername(username);
        history.setPhone(phone);
        history.setLoginTime(LocalDateTime.now());
        history.setLoginStatus(LoginStatus.SUCCESS);
        return history;
    }

    /**
     * 设置登录环境信息
     *
     * @param loginIp          登录IP
     * @param browser          浏览器
     * @param browserVersion   浏览器版本
     * @param operatingSystem  操作系统
     * @param deviceType       设备类型
     * @param userAgent        User-Agent
     * @return 当前对象（链式调用）
     */
    public UserLoginHistory withEnvironment(String loginIp, String browser, String browserVersion,
                                             String operatingSystem, DeviceType deviceType, String userAgent) {
        this.loginIp = loginIp;
        this.browser = browser;
        this.browserVersion = browserVersion;
        this.operatingSystem = operatingSystem;
        this.deviceType = deviceType;
        this.userAgent = userAgent;
        return this;
    }

    /**
     * 设置Token信息
     *
     * @param tokenId Token标识
     * @return 当前对象（链式调用）
     */
    public UserLoginHistory withToken(String tokenId) {
        this.tokenId = tokenId;
        return this;
    }

    /**
     * 标记登出
     */
    public void markLogout() {
        this.logoutTime = LocalDateTime.now();
    }

    /**
     * 判断是否登录成功
     *
     * @return true-登录成功，false-登录失败
     */
    public boolean isSuccess() {
        return LoginStatus.SUCCESS.equals(this.loginStatus);
    }

    /**
     * 判断是否已登出
     *
     * @return true-已登出，false-未登出
     */
    public boolean isLoggedOut() {
        return this.logoutTime != null;
    }

    // ========== 静态方法 ==========

    /**
     * 获取实体字段对应的数据库列名
     */
    public static String getTableField(Function<UserLoginHistory, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(UserLoginHistory.class, fieldGetter);
    }
}
