package com.thinkkit.sysModule.sysUser.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 在线用户管理入参（与 .NET OnlineUserManageDto 对齐）
 */
@Schema(description = "在线用户管理入参")
public class OnlineUserManageDto {

    @Data
    @Accessors(chain = true)
    @Schema(description = "在线用户查询")
    public static class QueryDto {

        private String username;
        private String phone;
        private String code;
        private String deviceType;
        private String loginIp;
        private Integer pageNum = 1;
        private Integer pageSize = 10;
    }
}
