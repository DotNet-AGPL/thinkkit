package com.thinkkit.sysModule.sysAi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * AI 助手请求 DTO
 */
public final class AiChatDto {

    private AiChatDto() {
    }

    /** 历史对话轮次 */
    @Data
    @Schema(description = "历史对话轮次")
    public static class HistoryTurnDto {
        @Schema(description = "角色：user / assistant")
        private String role;

        @Schema(description = "内容")
        private String content;
    }

    /** 提问 */
    @Data
    @Schema(description = "AI 提问")
    public static class ChatDto {
        @Schema(description = "问题")
        private String question;

        @Schema(description = "会话标识（空=新会话）")
        private String sessionId;

        @Schema(description = "历史对话（新会话时兜底）")
        private List<HistoryTurnDto> history;
    }

    /** 置顶 */
    @Data
    @Schema(description = "会话置顶")
    public static class PinDto {
        @Schema(description = "是否置顶")
        private Boolean pinned;
    }

    /** 改名 */
    @Data
    @Schema(description = "会话改名")
    public static class RenameDto {
        @Schema(description = "标题（空=恢复首问标题）")
        private String title;
    }

    /** 停止生成 */
    @Data
    @Schema(description = "停止生成")
    public static class CancelDTO {
        @Schema(description = "会话标识")
        private String sessionId;
    }
}
