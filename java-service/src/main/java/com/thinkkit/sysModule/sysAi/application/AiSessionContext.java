package com.thinkkit.sysModule.sysAi.application;

import com.thinkkit.sysModule.sysAi.config.AiProperties;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

/**
 * 当前 AI 请求的会话标识（供网关做路由与 prompt 缓存优化）。
 * <p>按用户稳定派生，而不是每个请求随机生成。</p>
 */
public final class AiSessionContext {

    private static final InheritableThreadLocal<String> CURRENT = new InheritableThreadLocal<>();
    private static final SecureRandom RANDOM = new SecureRandom();

    private AiSessionContext() {
    }

    public static String current() {
        return CURRENT.get();
    }

    public static Scope begin(String userCode, String conversationId) {
        var previous = CURRENT.get();
        CURRENT.set(conversationId == null || conversationId.isBlank()
                ? create(userCode)
                : conversationId.trim());
        return new Scope(previous);
    }

    /** 新建会话标识：ses_ + 12 字节随机数的十六进制（24 位） */
    public static String newConversationId() {
        var bytes = new byte[12];
        RANDOM.nextBytes(bytes);
        return "ses_" + HexFormat.of().formatHex(bytes);
    }

    /** 会话 ID：ses_ + userCode 的 SHA256 前 24 位（同一用户始终一致） */
    public static String create(String userCode) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            var hash = digest.digest((userCode == null ? "" : userCode).getBytes(StandardCharsets.UTF_8));
            return "ses_" + HexFormat.of().formatHex(hash).substring(0, 24);
        } catch (Exception e) {
            return newConversationId();
        }
    }

    /** 供测试/文档使用：AI 关闭时的默认行为参考值 */
    public static boolean disabled(AiProperties properties) {
        return !Boolean.TRUE.equals(properties.getEnabled());
    }

    public record Scope(String previous) implements AutoCloseable {
        @Override
        public void close() {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }
}
