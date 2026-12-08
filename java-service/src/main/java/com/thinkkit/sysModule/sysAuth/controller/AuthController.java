package com.thinkkit.sysModule.sysAuth.controller;

import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysAuth.dto.JwtResponse;
import com.thinkkit.sysModule.sysAuth.dto.LoginRequest;
import com.thinkkit.sysModule.sysAuth.application.AuthAppService;
import com.thinkkit.sysModule.sysUser.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 认证控制器
 */
@Tag(name = "认证管理", description = "用户登录、注册等认证相关接口")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthAppService authAppService;

    /**
     * 用户登录
     */
    @Operation(summary = "用户登录", description = "用户登录接口，支持用户名或手机号登录，返回 JWT Token")
    @PostMapping("/login")
    public Result<JwtResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return Result.success(authAppService.login(request, httpRequest));
    }

}
