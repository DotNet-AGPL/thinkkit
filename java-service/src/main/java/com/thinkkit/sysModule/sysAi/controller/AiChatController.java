package com.thinkkit.sysModule.sysAi.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysAi.application.AiCanceledException;
import com.thinkkit.sysModule.sysAi.application.AiCancelRegistry;
import com.thinkkit.sysModule.sysAi.application.AiChatAppService;
import com.thinkkit.sysModule.sysAi.application.AiPermissionGuard;
import com.thinkkit.sysModule.sysAi.dto.AiChatDto;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.SessionMessageVo;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.SessionVo;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.StreamEventVo;
import com.thinkkit.sysModule.sysUser.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * AI 助手对话接口
 */
@Slf4j
@Tag(name = "AI 助手", description = "对话、流式对话与会话管理")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/ai/chat")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatAppService aiChatAppService;
    private final AiPermissionGuard guard;
    private final AiCancelRegistry cancelRegistry;
    private final ObjectMapper objectMapper;

    @Operation(summary = "提问（非流式）")
    @PostMapping
    public Result<AiChatVo.AnswerVo> chat(@RequestBody AiChatDto.ChatDto request,
                                   @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.ASSISTANT);
        return Result.success(aiChatAppService.chat(user.getCode(), request));
    }

    /**
     * 提问（SSE 流式）。
     * <p>直接写 {@link HttpServletResponse} 而不是返回 SseEmitter：本项目用过滤器剥掉 {@code /api} 前缀，
     * 异步派发时请求路径不会再次被重写，会导致容器完成异步请求时 404，前端读不到流结束（loading 卡死）。</p>
     */
    @Operation(summary = "提问（SSE 流式）", description = "text/event-stream，事件类型 session/queued/step/delta/done/error")
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public void stream(@RequestBody AiChatDto.ChatDto request,
                       @AuthenticationPrincipal User user,
                       HttpServletResponse response) throws IOException {
        guard.require(user, AiPermissionGuard.ASSISTANT);

        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/event-stream; charset=utf-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");

        var writer = response.getWriter();
        var closed = new AtomicBoolean(false);
        var userCode = user.getCode();

        try {
            aiChatAppService.stream(userCode, request, event -> write(writer, closed, event));
        } catch (AiCanceledException ignored) {
            // 客户端已断开：静默结束
        } catch (Exception ex) {
            log.error("AI 流式对话异常 userCode={}", userCode, ex);
            write(writer, closed, AiChatVo.StreamEventVo.error("AI 服务暂时不可用", "502"));
        } finally {
            try {
                writer.flush();
            } catch (Exception ignored) {
                // 连接可能已被容器关闭
            }
        }
    }

    @Operation(summary = "停止生成")
    @PostMapping("/cancel")
    public Result<Void> cancel(@RequestBody AiChatDto.CancelDTO request,
                               @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.ASSISTANT);
        cancelRegistry.cancel(request.getSessionId());
        return Result.success();
    }

    @Operation(summary = "历史会话列表")
    @GetMapping("/sessions")
    public Result<Page<AiChatVo.SessionVo>> sessions(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "关键词") @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.ASSISTANT);
        return Result.success(aiChatAppService.sessions(user.getCode(), page, size, keyword));
    }

    @Operation(summary = "会话消息")
    @GetMapping("/sessions/{sessionId}")
    public Result<List<AiChatVo.SessionMessageVo>> messages(@PathVariable String sessionId,
                                                     @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.ASSISTANT);
        return Result.success(aiChatAppService.sessionMessages(user.getCode(), sessionId));
    }

    @Operation(summary = "会话置顶 / 取消置顶")
    @PutMapping("/sessions/{sessionId}/pin")
    public Result<Void> pin(@PathVariable String sessionId,
                            @RequestBody AiChatDto.PinDto request,
                            @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.ASSISTANT);
        aiChatAppService.pinSession(user.getCode(), sessionId, request.getPinned());
        return Result.success();
    }

    @Operation(summary = "会话改名（空标题 = 恢复首问标题）")
    @PutMapping("/sessions/{sessionId}/title")
    public Result<Void> rename(@PathVariable String sessionId,
                               @RequestBody AiChatDto.RenameDto request,
                               @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.ASSISTANT);
        aiChatAppService.renameSession(user.getCode(), sessionId, request.getTitle());
        return Result.success();
    }

    @Operation(summary = "删除（归档）会话")
    @DeleteMapping("/sessions/{sessionId}")
    public Result<Void> delete(@PathVariable String sessionId,
                               @AuthenticationPrincipal User user) {
        guard.require(user, AiPermissionGuard.ASSISTANT);
        aiChatAppService.deleteSession(user.getCode(), sessionId);
        return Result.success();
    }

    /** 写一个 SSE 帧并立即 flush；写失败视为客户端断开 */
    private void write(PrintWriter writer, AtomicBoolean closed, AiChatVo.StreamEventVo event) {
        if (closed.get()) {
            throw new AiCanceledException();
        }
        try {
            writer.write("data:" + objectMapper.writeValueAsString(event) + "\n\n");
            writer.flush();
        } catch (Exception ex) {
            closed.set(true);
            throw new AiCanceledException();
        }
    }
}