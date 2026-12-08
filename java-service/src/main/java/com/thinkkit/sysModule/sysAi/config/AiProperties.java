package com.thinkkit.sysModule.sysAi.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 助手行为参数（模型通道的 Key / 端点 / 并发由 sys_ai_provider 维护，不放在配置文件里）
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /** 是否启用 AI 助手（关闭后对话接口返回 503，其余接口仍可用） */
    private Boolean enabled = false;

    /** 单次模型调用超时（秒），从拿到通道槽位开始计时，排队不计入 */
    private Integer timeoutSeconds = 120;

    /** 单次提问最多工具调用次数 */
    private Integer maxToolCalls = 6;

    /** 单次查询最多返回行数 */
    private Integer maxRows = 50;

    /** 默认输出 token 预算 */
    private Integer maxOutputTokens = 2048;

    /** 默认 429 冷却秒数 */
    private Integer cooldownSeconds = 60;

    /** 携带的历史轮数 */
    private Integer historyTurns = 6;

    /** 历史总字数上限 */
    private Integer historyMaxChars = 6000;

    /** 历史单条字数上限 */
    private Integer historyMessageMaxChars = 2000;
}
