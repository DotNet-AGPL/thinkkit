package com.thinkkit.sysModule.sysAi.infrastructure.ai;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.thinkkit.sysModule.sysAi.application.AiClientFactory;
import com.thinkkit.sysModule.sysAi.application.AiProviderSnapshot;
import com.thinkkit.sysModule.sysAi.application.AiSessionContext;
import com.thinkkit.sysModule.sysAi.config.AiProperties;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 按通道配置构造 OpenAI 兼容客户端（每次新建，实例由通道池缓存复用）。
 * <p>会话头与额外请求头在每次 HTTP 调用时动态计算。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LangChain4jClientFactory implements AiClientFactory {

    /** 自有 User-Agent：部分网关要求客户端标识自己 */
    private static final String USER_AGENT = "ThinkKit/1.0";

    private final AiProperties properties;

    @Override
    public ChatModel createChat(AiProviderSnapshot snapshot) {
        if (!snapshot.isReady()) {
            throw new IllegalStateException("AI 通道配置不完整：" + snapshot.code());
        }

        return OpenAiChatModel.builder()
                .baseUrl(snapshot.baseUrl())
                .apiKey(snapshot.apiKey())
                .modelName(snapshot.model())
                .timeout(Duration.ofSeconds(safeTimeout() + 60L))
                .maxRetries(0)
                .temperature(0.2)
                .customHeaders(headers(snapshot))
                .build();
    }

    @Override
    public StreamingChatModel createStream(AiProviderSnapshot snapshot) {
        if (!snapshot.isReady()) {
            throw new IllegalStateException("AI 通道配置不完整：" + snapshot.code());
        }

        return OpenAiStreamingChatModel.builder()
                .baseUrl(snapshot.baseUrl())
                .apiKey(snapshot.apiKey())
                .modelName(snapshot.model())
                .timeout(Duration.ofSeconds(safeTimeout() + 60L))
                .temperature(0.2)
                .customHeaders(headers(snapshot))
                .build();
    }

    private long safeTimeout() {
        var seconds = properties.getTimeoutSeconds();
        return seconds == null || seconds <= 0 ? 120L : seconds;
    }

    /** 每次请求动态生成请求头（会话头值随当前会话变化） */
    private Supplier<Map<String, String>> headers(AiProviderSnapshot snapshot) {
        return () -> {
            var headers = new LinkedHashMap<String, String>();
            headers.put("User-Agent", USER_AGENT);

            var sessionHeader = snapshot.sessionHeader();
            var sessionId = AiSessionContext.current();
            if (sessionHeader != null && !sessionHeader.isBlank() && sessionId != null && !sessionId.isBlank()) {
                headers.put(sessionHeader.trim(), sessionId);
            }

            headers.putAll(parseHeaders(snapshot.extraHeaders()));
            return headers;
        };
    }

    /** 解析附加请求头（非法 JSON 静默忽略，避免一条配置写错导致整个通道不可用） */
    static Map<String, String> parseHeaders(String json) {
        var result = new LinkedHashMap<String, String>();
        if (json == null || json.isBlank()) {
            return result;
        }

        try {
            JSONObject object = JSONUtil.parseObj(json);
            for (var key : object.keySet()) {
                var value = object.get(key);
                if (value != null) {
                    result.put(key, String.valueOf(value));
                }
            }
        } catch (Exception ex) {
            log.debug("AI 通道额外请求头解析失败，已忽略: {}", ex.getMessage());
        }

        return result;
    }
}
