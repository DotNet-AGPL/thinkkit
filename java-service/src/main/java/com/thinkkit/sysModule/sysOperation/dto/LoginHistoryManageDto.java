package com.thinkkit.sysModule.sysOperation.dto;

import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory.LoginStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 登录历史管理入参（与 .NET LoginHistoryManageDto 对齐）
 */
@Schema(description = "登录历史管理入参")
public class LoginHistoryManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "登录历史查询")
    public static class QueryDto {

        private String userCode;
        private String username;
        private String phone;
        private LoginStatus loginStatus;
        private String loginIp;
        private String deviceType;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer pageNum = 1;
        private Integer pageSize = 10;
    }
}
