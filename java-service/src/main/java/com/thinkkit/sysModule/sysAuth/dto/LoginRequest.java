package com.thinkkit.sysModule.sysAuth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 用户登录请求DTO
 * 支持用户编码/手机号 + 密码登录
 */
@Data
@Accessors(chain = true)
@Schema(description = "用户登录请求DTO")
public class LoginRequest {

    /**
     * 登录账号（用户编码或手机号）
     */
    @Schema(description = "登录账号")
    @NotBlank(message = "登录账号不能为空")
    @Size(min = 3, max = 50, message = "登录账号长度必须在3-50之间")
    private String loginName;

    /**
     * 登录密码
     */
    @Schema(description = "登录密码")
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 100, message = "密码长度必须在6-100之间")
    private String password;
}
