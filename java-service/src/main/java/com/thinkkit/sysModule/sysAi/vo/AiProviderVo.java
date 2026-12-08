package com.thinkkit.sysModule.sysAi.vo;

import java.time.LocalDateTime;

/**
 * 模型通道视图对象（与 .NET AiProviderVo 对齐）
 */
public class AiProviderVo {

    /** 通道配置 + 运行态 */
    public record ProviderVo(String code,
                             String name,
                             String sessionHeader,
                             String baseUrl,
                             String model,
                             String apiKey,
                             int maxConcurrency,
                             int hitRate,
                             Integer maxOutputTokens,
                             Integer cooldownSeconds,
                             String extraHeaders,
                             boolean enabled,
                             String remark,
                             LocalDateTime createTime,
                             int inflight,
                             String status,
                             LocalDateTime coolingUntil,
                             LocalDateTime lastUsedTime,
                             String lastError) {
    }

    /** 通道连通性测试结果 */
    public record TestVo(boolean ok, long durationMs, String error) {
    }
}
