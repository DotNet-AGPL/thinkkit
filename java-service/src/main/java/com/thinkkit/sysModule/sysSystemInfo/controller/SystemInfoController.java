package com.thinkkit.sysModule.sysSystemInfo.controller;

import com.thinkkit.common.Result;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysSystemInfo.application.SystemInfoAppService;
import com.thinkkit.sysModule.sysSystemInfo.vo.SystemInfoVo;
import com.thinkkit.sysModule.sysUser.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统信息控制器（仅管理员）
 */
@Tag(name = "系统信息", description = "服务端系统信息接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/system")
@RequiredArgsConstructor
public class SystemInfoController {

    private final SystemInfoAppService systemInfoAppService;

    /**
     * 获取系统信息
     */
    @Operation(summary = "获取系统信息")
    @GetMapping("/info")
    public Result<SystemInfoVo> getSystemInfo(@AuthenticationPrincipal User user) {
        if (user == null || !user.isAdmin()) {
            throw new BusinessException(403, "无权限访问");
        }
        return Result.success(systemInfoAppService.getSystemInfo());
    }

    /**
     * 健康检查（与 .NET /system/health 对齐）
     */
    @Operation(summary = "健康检查")
    @GetMapping("/health")
    public Result<java.util.Map<String, Object>> health() {
        return Result.success(java.util.Map.of("status", "ok"));
    }
}
