package com.thinkkit.sysModule.sysAi.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysAi.application.AiChatAppService;
import com.thinkkit.sysModule.sysAi.application.AiPermissionGuard;
import com.thinkkit.sysModule.sysAi.application.AiToolRegistry;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.LogDetailVo;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.LogStatsVo;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.LogVo;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.ToolVo;
import com.thinkkit.sysModule.sysUser.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo;

/**
 * AI 运维接口（对话记录、统计、导出、工具清单）
 */
@Tag(name = "AI 运维", description = "对话记录与统计")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiOpsController {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final AiChatAppService aiChatAppService;
    private final AiToolRegistry aiToolRegistry;
    private final AiPermissionGuard guard;

    @Operation(summary = "对话记录分页")
    @GetMapping("/logs")
    public Result<Page<AiChatVo.LogVo>> logs(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "用户编码") @RequestParam(required = false) String userCode,
            @Parameter(description = "状态") @RequestParam(required = false) String status,
            @Parameter(description = "错误码") @RequestParam(required = false) String errorCode,
            @Parameter(description = "关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "开始时间") @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @Parameter(description = "结束时间") @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.OPS);
        return Result.success(aiChatAppService.logs(page, size, userCode, status, errorCode, keyword, from, to));
    }

    @Operation(summary = "调用统计")
    @GetMapping("/logs/stats")
    public Result<AiChatVo.LogStatsVo> stats(
            @Parameter(description = "天数") @RequestParam(defaultValue = "7") int days,
            @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.OPS);
        return Result.success(aiChatAppService.stats(days));
    }

    @Operation(summary = "记录详情")
    @GetMapping("/logs/{id}")
    public Result<AiChatVo.LogDetailVo> detail(@PathVariable Long id,
                                        @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.OPS);
        return Result.success(aiChatAppService.logDetail(id));
    }

    @Operation(summary = "导出 CSV（按当前筛选，最多 5000 条）")
    @GetMapping("/logs/export")
    public void export(
            @RequestParam(required = false) String userCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String errorCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @AuthenticationPrincipal User user,
            HttpServletResponse response) throws IOException {
        guard.require(user, AiPermissionGuard.OPS);

        var rows = aiChatAppService.logsForExport(userCode, status, errorCode, keyword, from, to);

        var csv = new StringBuilder();
        csv.append("时间,用户,问题,状态,错误码,模型,通道,会话ID,输入Token,缓存Token,输出Token,耗时ms,首字ms\n");
        for (var row : rows) {
            csv.append(String.join(",",
                    csv(row.createTime() == null ? "" : row.createTime().format(TIME)),
                    csv(row.userCode()),
                    csv(row.question()),
                    csv(row.status()),
                    csv(row.errorCode()),
                    csv(row.model()),
                    csv(row.providerCode()),
                    csv(row.sessionId()),
                    row.promptTokens() == null ? "" : String.valueOf(row.promptTokens()),
                    row.cachedTokens() == null ? "" : String.valueOf(row.cachedTokens()),
                    row.completionTokens() == null ? "" : String.valueOf(row.completionTokens()),
                    String.valueOf(row.durationMs()),
                    row.firstTokenMs() == null ? "" : String.valueOf(row.firstTokenMs())))
                    .append('\n');
        }

        response.setContentType("text/csv; charset=utf-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"ai-chat-" + LocalDateTime.now().format(FILE_TIME) + ".csv\"");
        response.getOutputStream().write(("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8));
        response.flushBuffer();
    }

    @Operation(summary = "常驻工具清单")
    @GetMapping("/tools")
    public Result<List<AiChatVo.ToolVo>> tools(@AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.OPS);
        return Result.success(aiToolRegistry.describe());
    }

    private static String csv(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        var text = value.replace("\r", " ").replace("\n", " ");
        return text.contains(",") || text.contains("\"")
                ? "\"" + text.replace("\"", "\"\"") + "\""
                : text;
    }
}