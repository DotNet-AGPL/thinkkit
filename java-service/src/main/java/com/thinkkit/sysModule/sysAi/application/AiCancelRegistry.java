package com.thinkkit.sysModule.sysAi.application;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 停止生成信号表（进程内）。
 * <p>Servlet 同步写出无法可靠感知客户端断开（短回答可能全部写入内核缓冲区而不报错），
 * 因此由前端在「停止」时显式调用取消接口，服务端在下一个检查点停止转发并记 CANCELED。</p>
 */
@Component
public class AiCancelRegistry {

    /** 信号有效期：超过 2 分钟视为过期（防止误留导致下一轮被取消） */
    private static final long TTL_MILLIS = 120_000L;

    private final Map<String, Long> canceled = new ConcurrentHashMap<>();

    public void cancel(String sessionId) {
        if (sessionId != null && !sessionId.isBlank()) {
            canceled.put(sessionId.trim(), System.currentTimeMillis());
        }
    }

    public boolean isCanceled(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return false;
        }
        var at = canceled.get(sessionId);
        if (at == null) {
            return false;
        }
        if (System.currentTimeMillis() - at > TTL_MILLIS) {
            canceled.remove(sessionId);
            return false;
        }
        return true;
    }

    /** 新请求开始前清理，避免上一轮的取消信号误伤本轮 */
    public void clear(String sessionId) {
        if (sessionId != null && !sessionId.isBlank()) {
            canceled.remove(sessionId.trim());
        }
    }
}
