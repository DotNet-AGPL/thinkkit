package com.thinkkit.sysModule.sysUser.vo;

import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory.DeviceType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 在线用户管理视图对象（与 .NET OnlineUserManageVo 对齐）
 */
@Schema(description = "在线用户管理视图对象")
public class OnlineUserManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "在线用户")
    public static class UserVo {

        private Long id;
        private String userCode;
        private String username;
        private String phone;
        private LocalDateTime loginTime;
        private String loginIp;
        private String loginLocation;
        private String browser;
        private String browserVersion;
        private String operatingSystem;
        private DeviceType deviceType;
        private String tokenId;
        private Long onlineDuration;
        private LocalDateTime tokenExpireTime;
        private LocalDateTime lastAccessTime;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "在线统计")
    public static class StatisticsVo {

        private Long totalCount;
        private Long userCount;
        private Long sessionCount;
        private Long pcCount;
        private Long mobileCount;
        private Long tabletCount;
        private Map<String, Long> deviceTypeStatistics;
    }
}
