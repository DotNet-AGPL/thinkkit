package com.thinkkit.sysModule.sysAi.application;

/**
 * 通道配置快照（不可变）
 */
public record AiProviderSnapshot(String code,
                                 String name,
                                 String sessionHeader,
                                 String baseUrl,
                                 String model,
                                 String apiKey,
                                 Integer maxConcurrency,
                                 Integer hitRate,
                                 Integer maxOutputTokens,
                                 Integer cooldownSeconds,
                                 String extraHeaders,
                                 Boolean enabled) {

    /** 配置是否完整（端点 / 模型 / Key 都非空） */
    public boolean isReady() {
        return hasText(baseUrl) && hasText(model) && hasText(apiKey);
    }

    /** 连接指纹：影响 HTTP 调用的字段 */
    public String fingerprint() {
        return String.join("\u0001",
                nullSafe(sessionHeader), nullSafe(baseUrl), nullSafe(model),
                nullSafe(apiKey), nullSafe(extraHeaders));
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
