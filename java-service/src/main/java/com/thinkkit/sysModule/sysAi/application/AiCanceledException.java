package com.thinkkit.sysModule.sysAi.application;

/**
 * 客户端主动中断（前端停止生成 / 关页）
 */
public class AiCanceledException extends RuntimeException {
    public AiCanceledException() {
        super("请求已取消");
    }
}
