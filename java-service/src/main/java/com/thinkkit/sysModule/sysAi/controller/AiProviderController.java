package com.thinkkit.sysModule.sysAi.controller;

import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysAi.application.AiPermissionGuard;
import com.thinkkit.sysModule.sysAi.application.AiProviderAppService;
import com.thinkkit.sysModule.sysAi.dto.AiProviderDto;
import com.thinkkit.sysModule.sysAi.vo.AiProviderVo;
import com.thinkkit.sysModule.sysUser.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * AI 模型通道管理接口（管理员维护）
 */
@Tag(name = "AI 模型通道", description = "通道 CRUD / 启停 / 连通性测试 / 重载")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/ai/providers")
@RequiredArgsConstructor
public class AiProviderController {

    private final AiProviderAppService aiProviderAppService;
    private final AiPermissionGuard guard;

    @Operation(summary = "通道列表（配置 + 运行态）")
    @GetMapping
    public Result<List<AiProviderVo.ProviderVo>> list(@AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.PROVIDER);
        return Result.success(aiProviderAppService.list());
    }

    @Operation(summary = "新增通道")
    @PostMapping
    public Result<String> create(@RequestBody AiProviderDto.SaveDto request,
                                 @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.PROVIDER);
        return Result.success(aiProviderAppService.create(request));
    }

    @Operation(summary = "编辑通道")
    @PutMapping("/{code}")
    public Result<Void> update(@PathVariable String code,
                               @RequestBody AiProviderDto.SaveDto request,
                               @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.PROVIDER);
        aiProviderAppService.update(code, request);
        return Result.success();
    }

    @Operation(summary = "启用 / 停用")
    @PutMapping("/{code}/enabled")
    public Result<Void> toggle(@PathVariable String code,
                               @RequestBody AiProviderDto.ToggleDto request,
                               @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.PROVIDER);
        aiProviderAppService.toggle(code, request.getEnabled());
        return Result.success();
    }

    @Operation(summary = "连通性测试")
    @PostMapping("/{code}/test")
    public Result<AiProviderVo.TestVo> test(@PathVariable String code,
                                 @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.PROVIDER);
        return Result.success(aiProviderAppService.test(code));
    }

    @Operation(summary = "手动刷新缓存")
    @PostMapping("/reload")
    public Result<Void> reload(@AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.PROVIDER);
        aiProviderAppService.reload();
        return Result.success();
    }
}