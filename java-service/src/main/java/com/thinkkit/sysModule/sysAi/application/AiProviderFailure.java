package com.thinkkit.sysModule.sysAi.application;

/**
 * 通道失败类型（决定冷却 / 失效 / 换通道）
 */
public enum AiProviderFailure {
    /** 瞬时故障（5xx / 网络 / 超时）：退避后换通道 */
    TRANSIENT,
    /** 限流 429：冷却 */
    QUOTA,
    /** 401 / 403：进程内永久失效 */
    UNAUTHORIZED,
    /** 配置错误（4xx）：冷却 */
    MISCONFIGURED,
    /** 其他致命问题：直接放弃 */
    FATAL
}
