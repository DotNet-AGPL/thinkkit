package com.thinkkit.sysModule.sysAi.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 对话视图对象（与 .NET AiChatVo 对齐）
 */
public class AiChatVo {

    /** 提问回答 */
    public record AnswerVo(String answer,
                           boolean canContinue,
                           String sessionId,
                           long durationMs,
                           List<ToolCallVo> toolCalls) {
    }

    /** 历史会话概要 */
    public record SessionVo(String sessionId,
                             String firstQuestion,
                             String title,
                             boolean pinned,
                             LocalDateTime lastTime,
                             int turns,
                             long promptTokens,
                             long cachedTokens,
                             String status) {
    }

    /** 会话消息 */
    public record SessionMessageVo(String role, String content, LocalDateTime createTime, long durationMs) {
    }

    /** 对话记录（运维列表行） */
    public record LogVo(Long id,
                         String userCode,
                         String question,
                         String status,
                         String errorCode,
                         String model,
                         String providerCode,
                         String sessionId,
                         Integer promptTokens,
                         Integer completionTokens,
                         Integer cachedTokens,
                         long durationMs,
                         Long firstTokenMs,
                         LocalDateTime createTime) {
    }

    /** 记录详情 */
    public record LogDetailVo(LogVo log, String answer, String toolCalls) {
    }

    /** 近 N 天调用统计 */
    public record LogStatsVo(int total,
                              int ok,
                              int error,
                              int timeout,
                              int maxCalls,
                              int canceled,
                              long avgDurationMs,
                              long avgFirstTokenMs,
                              long p50DurationMs,
                              long p95DurationMs,
                              double cacheRate,
                              List<ErrorCodeCountVo> errorCodes) {
    }

    /** 错误码计数 */
    public record ErrorCodeCountVo(String code, int count) {
    }

    /** 工具清单项（AI 运维页展示） */
    public record ToolVo(String name, String summary, String description) {
    }

    /** 工具调用明细 */
    public record ToolCallVo(String name, String arguments) {
    }

    /**
     * SSE 事件（前端按 data: {json} 解析）
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class StreamEventVo {

        private String type;
        private String sessionId;
        private String name;
        private String arguments;
        private String text;
        private String answer;
        private Long durationMs;
        private List<ToolCallVo> toolCalls;
        private String message;
        private String code;

        public static StreamEventVo session(String sessionId) {
            var e = new StreamEventVo();
            e.type = "session";
            e.sessionId = sessionId;
            return e;
        }

        public static StreamEventVo queued(String message) {
            var e = new StreamEventVo();
            e.type = "queued";
            e.message = message;
            return e;
        }

        public static StreamEventVo step(String name, String arguments) {
            var e = new StreamEventVo();
            e.type = "step";
            e.name = name;
            e.arguments = arguments;
            return e;
        }

        public static StreamEventVo delta(String text) {
            var e = new StreamEventVo();
            e.type = "delta";
            e.text = text;
            return e;
        }

        public static StreamEventVo done(String answer, String sessionId, long durationMs, List<ToolCallVo> toolCalls) {
            var e = new StreamEventVo();
            e.type = "done";
            e.answer = answer;
            e.sessionId = sessionId;
            e.durationMs = durationMs;
            e.toolCalls = toolCalls;
            return e;
        }

        public static StreamEventVo error(String message, String code) {
            var e = new StreamEventVo();
            e.type = "error";
            e.message = message;
            e.code = code;
            return e;
        }

        public String getType() {
            return type;
        }

        public String getSessionId() {
            return sessionId;
        }

        public String getName() {
            return name;
        }

        public String getArguments() {
            return arguments;
        }

        public String getText() {
            return text;
        }

        public String getAnswer() {
            return answer;
        }

        public Long getDurationMs() {
            return durationMs;
        }

        public List<ToolCallVo> getToolCalls() {
            return toolCalls;
        }

        public String getMessage() {
            return message;
        }

        public String getCode() {
            return code;
        }
    }
}
