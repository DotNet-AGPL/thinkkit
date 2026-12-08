package com.thinkkit.sysModule.sysAi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 模型通道维护 DTO
 */
public final class AiProviderDto {

    private AiProviderDto() {
    }

    /** 新增 / 编辑 */
    @Data
    @Schema(description = "模型通道保存")
    public static class SaveDto {
        @Schema(description = "显示名称")
        private String name;

        @Schema(description = "动态会话头名称")
        private String sessionHeader;

        @Schema(description = "OpenAI 兼容端点")
        private String baseUrl;

        @Schema(description = "模型标识")
        private String model;

        @Schema(description = "API Key")
        private String apiKey;

        @Schema(description = "并发上限 1-32")
        private Integer maxConcurrency = 1;

        @Schema(description = "命中权重 1-100")
        private Integer hitRate = 50;

        @Schema(description = "输出 token 预算")
        private Integer maxOutputTokens;

        @Schema(description = "冷却秒数")
        private Integer cooldownSeconds;

        @Schema(description = "额外请求头 JSON")
        private String extraHeaders;

        @Schema(description = "是否启用")
        private Boolean enabled = true;

        @Schema(description = "备注")
        private String remark;
    }

    /** 启用 / 停用 */
    @Data
    @Schema(description = "通道启停")
    public static class ToggleDto {
        @Schema(description = "是否启用")
        private Boolean enabled;
    }
}
