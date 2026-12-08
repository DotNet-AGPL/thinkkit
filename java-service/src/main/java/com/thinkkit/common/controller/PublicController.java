package com.thinkkit.common.controller;

import com.thinkkit.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 公开访问控制器
 * 
 * <p>该控制器提供的接口不需要 JWT 认证即可访问，用于测试白名单功能。</p>
 * 
 * <p>这些端点可用于：</p>
 * <ul>
 *   <li>健康检查</li>
 *   <li>服务状态监控</li>
 *   <li>公开信息获取</li>
 * </ul>
 **/
@Tag(name = "公开接口", description = "无需认证即可访问的公开接口")
@Slf4j
@RestController
@RequestMapping("/public")
public class PublicController {

    private final org.springframework.core.env.Environment environment;

    public PublicController(org.springframework.core.env.Environment environment) {
        this.environment = environment;
    }

    /**
     * 健康检查端点
     *
     * @return 服务状态信息
     */
    @Operation(summary = "健康检查", description = "检查服务运行状态")
    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        log.debug("接收到健康检查请求");

        return Result.success(Map.of(
                "status", "ok",
                "timestamp", LocalDateTime.now()
        ));
    }

    /**
     * 服务信息端点
     *
     * @return 服务基本信息
     */
    @Operation(summary = "服务信息", description = "获取服务基本信息")
    @GetMapping("/info")
    public Result<Map<String, String>> info() {
        log.debug("接收到服务信息请求");

        var profiles = environment.getActiveProfiles();
        var profile = profiles.length > 0 ? profiles[0] : "default";
        var env = "dev".equals(profile) ? "Development" : ("test".equals(profile) ? "Test" : "Production");

        return Result.success(Map.of(
                "appName", "ThinkKit",
                "version", "1.0.0",
                "environment", env
        ));
    }
}
