package com.thinkkit.sysModule.sysAi.application;

import com.thinkkit.sysModule.sysAi.config.AiProperties;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.exception.AuthenticationException;
import dev.langchain4j.exception.HttpException;
import dev.langchain4j.exception.InternalServerException;
import dev.langchain4j.exception.InvalidRequestException;
import dev.langchain4j.exception.ModelNotFoundException;
import dev.langchain4j.exception.RateLimitException;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * 通道池客户端：按通道并发上限取槽位，429 / 401 / 5xx 时自动换下一个通道重试（最多切换 2 次）。
 * <p>流式只能在「首个增量之前」切换通道：一旦给用户吐了字，换通道会导致内容重复或跳变。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiPooledClient {

    private static final int MAX_SWITCHES = 2;
    private static final double TEMPERATURE = 0.2;

    private final AiProviderPool pool;
    private final AiProperties properties;

    /** 非流式调用 */
    public ChatResponse chat(List<ChatMessage> messages,
                             List<ToolSpecification> tools,
                             Integer maxOutputTokens,
                             String sessionKey) {
        return chat(messages, tools, maxOutputTokens, sessionKey, null);
    }

    /** 非流式调用（可指定超时秒数） */
    public ChatResponse chat(List<ChatMessage> messages,
                             List<ToolSpecification> tools,
                             Integer maxOutputTokens,
                             String sessionKey,
                             Integer timeoutSeconds) {
        var trace = AiCallContext.current();
        var switches = 0;
        var tried = new java.util.HashSet<String>();
        AiProviderLease lease = null;
        var timeout = timeoutSeconds == null || timeoutSeconds <= 0
                ? (properties.getTimeoutSeconds() == null ? 120 : properties.getTimeoutSeconds())
                : timeoutSeconds;

        try {
            while (true) {
                if (lease == null) {
                    lease = pool.acquire(trace != null ? trace.sessionKey() : sessionKey, tried);
                }

                var provider = lease.provider();
                if (trace != null) {
                    trace.use(provider.code(), provider.model());
                }

                try {
                    var request = buildRequest(messages, tools, maxOutputTokens, provider);
                    // 用异步接口 + 显式超时：底层 HTTP 卡住时也能按时释放通道槽位
                    var response = lease.runtime().chatModel().chatAsync(request)
                            .get(timeout, TimeUnit.SECONDS);
                    pool.reportSuccess(lease);
                    return response;
                } catch (java.util.concurrent.TimeoutException ex) {
                    throw new AiTimeoutException("AI 响应超时，请稍后重试");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new AiCanceledException();
                } catch (java.util.concurrent.ExecutionException ex) {
                    var cause = ex.getCause() == null ? ex : ex.getCause();
                    var failure = classify(cause);
                    var providerCode = provider.code();

                    pool.reportFailure(lease, failure, cause.getMessage());
                    tried.add(providerCode);
                    lease.close();
                    lease = null;

                    if (failure == AiProviderFailure.FATAL || switches >= MAX_SWITCHES) {
                        throw cause instanceof RuntimeException runtime ? runtime : new RuntimeException(cause);
                    }

                    switches++;
                    log.warn("AI 通道失败，切换下一个 code={} kind={} switch={} message={}",
                            providerCode, failure, switches, cause.getMessage());

                    backoff(failure, switches);
                }
            }
        } finally {
            if (lease != null) {
                lease.close();
            }
        }
    }

    /** 流式调用：文本增量实时回调，返回最终响应（含 tool_calls） */
    public ChatResponse stream(List<ChatMessage> messages,
                               List<ToolSpecification> tools,
                               Integer maxOutputTokens,
                               String sessionKey,
                               Consumer<String> onDelta) {
        var trace = AiCallContext.current();
        var switches = 0;
        var tried = new java.util.HashSet<String>();

        while (true) {
            var lease = pool.acquire(trace != null ? trace.sessionKey() : sessionKey, tried);
            var emitted = new AtomicBoolean(false);
            var closed = new AtomicBoolean(false);
            Throwable failure = null;

            try {
                var provider = lease.provider();
                if (trace != null) {
                    trace.use(provider.code(), provider.model());
                }

                var request = buildRequest(messages, tools, maxOutputTokens, provider);
                var future = new CompletableFuture<ChatResponse>();

                lease.runtime().streamModel().chat(request, new StreamingChatResponseHandler() {
                    @Override
                    public void onPartialResponse(String partialResponse) {
                        if (closed.get() || partialResponse == null || partialResponse.isEmpty()) {
                            return;
                        }
                        emitted.set(true);
                        try {
                            onDelta.accept(partialResponse);
                        } catch (Exception ex) {
                            closed.set(true);
                            log.debug("SSE 下游已关闭，停止转发增量: {}", ex.getMessage());
                        }
                    }

                    @Override
                    public void onCompleteResponse(ChatResponse completeResponse) {
                        future.complete(completeResponse);
                    }

                    @Override
                    public void onError(Throwable error) {
                        future.completeExceptionally(error);
                    }
                });

                try {
                    var timeoutSeconds = properties.getTimeoutSeconds() == null ? 120 : properties.getTimeoutSeconds();
                    var response = future.get(timeoutSeconds, TimeUnit.SECONDS);
                    pool.reportSuccess(lease);
                    lease.close();
                    return response;
                } catch (java.util.concurrent.TimeoutException ex) {
                    closed.set(true);
                    throw new AiTimeoutException("AI 响应超时，请稍后重试");
                } catch (InterruptedException ex) {
                    closed.set(true);
                    Thread.currentThread().interrupt();
                    throw new AiCanceledException();
                } catch (java.util.concurrent.ExecutionException ex) {
                    failure = ex.getCause() != null ? ex.getCause() : ex;
                }
            } catch (AiTimeoutException | AiCanceledException ex) {
                lease.close();
                throw ex;
            } catch (RuntimeException ex) {
                failure = ex;
            }

            // 走到这里一定是失败
            try {
                var kind = classify(failure);
                var failedCode = lease.provider().code();
                tried.add(failedCode);
                pool.reportFailure(lease, kind, failure == null ? null : failure.getMessage());

                if (emitted.get() || kind == AiProviderFailure.FATAL || switches >= MAX_SWITCHES) {
                    throw rethrow(failure);
                }

                switches++;
                log.warn("AI 流式通道失败，切换下一个 code={} kind={} switch={} message={}",
                        failedCode, kind, switches, failure == null ? null : failure.getMessage());

                backoff(kind, switches);
            } finally {
                lease.close();
            }
        }
    }

    private ChatRequest buildRequest(List<ChatMessage> messages,
                                     List<ToolSpecification> tools,
                                     Integer maxOutputTokens,
                                     AiProviderSnapshot provider) {
        var builder = ChatRequest.builder()
                .messages(messages)
                .temperature(TEMPERATURE);

        var budget = resolveBudget(maxOutputTokens, provider);
        if (budget != null) {
            builder.maxOutputTokens(budget);
        }

        if (tools != null && !tools.isEmpty()) {
            builder.toolSpecifications(tools);
        }

        return builder.build();
    }

    /** 通道可覆盖输出预算（不低于 256，避免推理模型返回空内容） */
    private Integer resolveBudget(Integer requested, AiProviderSnapshot provider) {
        if (provider.maxOutputTokens() != null && provider.maxOutputTokens() > 0) {
            return Math.max(provider.maxOutputTokens(), 256);
        }
        if (requested != null && requested > 0) {
            return Math.max(requested, 256);
        }
        var global = properties.getMaxOutputTokens();
        return global == null ? null : Math.max(global, 256);
    }

    /** 异常分类（决定冷却、失效还是直接放弃） */
    static AiProviderFailure classify(Throwable ex) {
        if (ex instanceof HttpException http) {
            var status = http.statusCode();
            if (status == 429) {
                return AiProviderFailure.QUOTA;
            }
            if (status == 401 || status == 403) {
                return AiProviderFailure.UNAUTHORIZED;
            }
            if (status == 400 || status == 404 || status == 422) {
                return AiProviderFailure.MISCONFIGURED;
            }
            if (status >= 500) {
                return AiProviderFailure.TRANSIENT;
            }
            return AiProviderFailure.FATAL;
        }
        if (ex instanceof RateLimitException) {
            return AiProviderFailure.QUOTA;
        }
        if (ex instanceof AuthenticationException) {
            return AiProviderFailure.UNAUTHORIZED;
        }
        if (ex instanceof InvalidRequestException || ex instanceof ModelNotFoundException) {
            return AiProviderFailure.MISCONFIGURED;
        }
        if (ex instanceof InternalServerException || ex instanceof dev.langchain4j.exception.TimeoutException) {
            return AiProviderFailure.TRANSIENT;
        }
        // 连接类故障（DNS 解析失败 / 连接被拒 / 连接中断）应换通道重试，而不是直接失败
        if (ex instanceof dev.langchain4j.exception.UnresolvedModelServerException
            || ex instanceof java.net.ConnectException
            || ex instanceof java.net.UnknownHostException
            || ex instanceof java.nio.channels.UnresolvedAddressException
            || ex instanceof java.nio.channels.ClosedChannelException) {
            return AiProviderFailure.TRANSIENT;
        }
        if (ex instanceof dev.langchain4j.exception.LangChain4jException && ex.getCause() instanceof java.io.IOException) {
            return AiProviderFailure.TRANSIENT;
        }
        if (ex instanceof java.io.IOException || ex instanceof java.net.http.HttpTimeoutException) {
            return AiProviderFailure.TRANSIENT;
        }
        return AiProviderFailure.FATAL;
    }

    /** 切换通道前的退避（限流/凭据/配置问题直接换，其它类型短暂等待） */
    private void backoff(AiProviderFailure failure, int switches) {
        if (failure != AiProviderFailure.TRANSIENT) {
            return;
        }
        try {
            Thread.sleep(500L * switches);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiCanceledException();
        }
    }

    private static RuntimeException rethrow(Throwable failure) {
        if (failure instanceof RuntimeException runtime) {
            return runtime;
        }
        return new RuntimeException(failure);
    }
}
