package com.thinkkit.sysModule.sysOperation.vo;

import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory.DeviceType;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory.LoginStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 登录历史管理视图对象（与 .NET LoginHistoryManageVo 对齐）
 */
@Schema(description = "登录历史管理视图对象")
public class LoginHistoryManageVo {

    @Data
    @Accessors(chain = true)
    @Schema(description = "登录历史")
    public static class LogVo {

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
        private LoginStatus loginStatus;
        private String failReason;
        private LocalDateTime logoutTime;
        private Long onlineDuration;
        private String tokenId;
        private String userAgent;
        private LocalDateTime createTime;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "每日登录数")
    public static class DailyCountVo {

        private LocalDate date;
        private Long count;
        private Long successCount;
        private Long failedCount;
    }

    @Data
    @Accessors(chain = true)
    @Schema(description = "登录统计")
    public static class StatisticsVo {

        private Long totalLoginCount;
        private Long successLoginCount;
        private Long failedLoginCount;
        private Long todayLoginCount;
        private Long weekLoginCount;
        private Long monthLoginCount;
        private Long activeUserCount;
        private Long uniqueIpCount;
        private List<DailyCountVo> dailyLoginCounts;
        private Map<String, Long> browserStatistics;
        private Map<String, Long> osStatistics;
        private Map<String, Long> deviceTypeStatistics;
    }
}
