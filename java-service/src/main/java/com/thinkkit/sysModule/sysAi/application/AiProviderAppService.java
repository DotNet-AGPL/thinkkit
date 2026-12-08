package com.thinkkit.sysModule.sysAi.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysAi.config.AiProperties;
import com.thinkkit.sysModule.sysAi.domain.AiProvider;
import com.thinkkit.sysModule.sysAi.domain.AiProviderRepository;
import com.thinkkit.sysModule.sysAi.dto.AiProviderDto;
import com.thinkkit.sysModule.sysAi.vo.AiProviderVo;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.request.ChatRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AI 模型通道管理（管理员维护：Key、并发、命中权重、启停、连通性测试）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiProviderAppService {

    private static final int MIN_CONCURRENCY = 1;
    private static final int MAX_CONCURRENCY = 32;
    private static final int MIN_HIT_RATE = 1;
    private static final int MAX_HIT_RATE = 100;
    private static final int MIN_OUTPUT_TOKENS = 256;

    private final AiProviderRepository repository;
    private final AiProviderPool pool;
    private final AiClientFactory clientFactory;
    private final AiProperties properties;
    private final ObjectMapper objectMapper;

    /** 通道列表（配置直查库 + 运行态取自池快照） */
    public List<AiProviderVo.ProviderVo> list() {
        var runtime = pool.snapshot().stream()
                .collect(Collectors.toMap(r -> r.config().code(), Function.identity(), (a, b) -> a));

        return repository.findAllCurrent().stream()
                .map(entity -> toVo(entity, runtime.get(entity.getCode())))
                .toList();
    }

    /** 新增通道 */
    public String create(AiProviderDto.SaveDto dto) {
        var entity = new AiProvider();
        apply(dto, entity);
        validate(entity);

        repository.insert(entity);
        pool.reload();

        return entity.getCode();
    }

    /** 编辑通道（版本化：关旧开新） */
    public void update(String code, AiProviderDto.SaveDto dto) {
        var current = requireCurrent(code);

        var next = current.copy();
        apply(dto, next);
        validate(next);

        repository.update(current, next);
        pool.forgetSticky(code);
        pool.reload();
    }

    /** 启用 / 停用 */
    public void toggle(String code, Boolean enabled) {
        var current = requireCurrent(code);
        var target = Boolean.TRUE.equals(enabled);

        if (Boolean.TRUE.equals(current.getEnabled()) == target) {
            return;
        }

        var next = current.copy();
        next.setEnabled(target);
        repository.update(current, next);

        pool.forgetSticky(code);
        pool.reload();
    }

    /**
     * 连通性测试：用该通道自己的客户端发一条最小请求。
     * <p>只验证能否通、耗时多少，不计入对话日志；停用的通道同样可测。</p>
     */
    public AiProviderVo.TestVo test(String code) {
        var current = requireCurrent(code);
        var snapshot = toSnapshot(current);

        if (!snapshot.isReady()) {
            return new AiProviderVo.TestVo(false, 0, "配置不完整（端点 / 模型 / Key 不能为空）");
        }

        var startedAt = System.nanoTime();

        try (var session = AiSessionContext.begin("ai-provider-test", null)) {
            var model = clientFactory.createChat(snapshot);
            var request = ChatRequest.builder()
                    .messages(List.of(UserMessage.from("ping")))
                    .temperature(0.0)
                    .maxOutputTokens(MIN_OUTPUT_TOKENS)
                    .build();

            var response = model.chatAsync(request).get(20, TimeUnit.SECONDS);
            var duration = (System.nanoTime() - startedAt) / 1_000_000;

            var text = response.aiMessage() == null ? "" : response.aiMessage().text();
            var hint = text == null || text.isBlank()
                    ? "通道可用，但未返回文本（可能是推理模型 token 预算偏小）"
                    : null;

            return new AiProviderVo.TestVo(true, duration, hint);
        } catch (Exception ex) {
            var duration = (System.nanoTime() - startedAt) / 1_000_000;
            log.warn("AI 通道连通性测试失败 code={}", code, ex);
            return new AiProviderVo.TestVo(false, duration, truncate(ex.getMessage(), 300));
        }
    }

    /** 手动刷新缓存 */
    public void reload() {
        pool.reload();
    }

    // ==================== 内部 ====================

    private AiProvider requireCurrent(String code) {
        var entity = repository.findByCode(code);
        if (entity == null) {
            throw new BusinessException(404, "通道不存在");
        }
        return entity;
    }

    private void apply(AiProviderDto.SaveDto dto, AiProvider entity) {
        entity.setName(trim(dto.getName()));
        entity.setSessionHeader(trim(dto.getSessionHeader()));
        entity.setBaseUrl(trim(dto.getBaseUrl()));
        entity.setModel(trim(dto.getModel()));
        entity.setApiKey(trim(dto.getApiKey()));

        entity.setMaxConcurrency(clamp(dto.getMaxConcurrency(), MIN_CONCURRENCY, MAX_CONCURRENCY, 1));
        entity.setHitRate(clamp(dto.getHitRate(), MIN_HIT_RATE, MAX_HIT_RATE, 50));

        // 推理模型的思考 token 也计入输出预算，低于下限会返回空内容 → 保存时就抬到下限
        entity.setMaxOutputTokens(dto.getMaxOutputTokens() != null && dto.getMaxOutputTokens() > 0
                ? Math.max(dto.getMaxOutputTokens(), MIN_OUTPUT_TOKENS)
                : null);

        entity.setCooldownSeconds(dto.getCooldownSeconds() != null && dto.getCooldownSeconds() > 0
                ? dto.getCooldownSeconds()
                : null);

        entity.setExtraHeaders(trim(dto.getExtraHeaders()));
        entity.setEnabled(dto.getEnabled() == null || dto.getEnabled());
        entity.setRemark(trim(dto.getRemark()));
    }

    private void validate(AiProvider entity) {
        if (entity.getBaseUrl() == null || entity.getBaseUrl().isBlank()) {
            throw new BusinessException(400, "端点不能为空");
        }

        try {
            var uri = URI.create(entity.getBaseUrl());
            var scheme = uri.getScheme();
            if (scheme == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException("scheme");
            }
        } catch (Exception ex) {
            throw new BusinessException(400, "端点必须是 http/https 绝对地址");
        }

        if (entity.getModel() == null || entity.getModel().isBlank()) {
            throw new BusinessException(400, "模型标识不能为空");
        }

        if (entity.getApiKey() == null || entity.getApiKey().isBlank()) {
            throw new BusinessException(400, "API Key 不能为空");
        }

        if (entity.getExtraHeaders() == null || entity.getExtraHeaders().isBlank()) {
            return;
        }

        try {
            var node = objectMapper.readTree(entity.getExtraHeaders());
            if (node == null || !node.isObject()) {
                throw new BusinessException(400, "额外请求头必须是 JSON 对象");
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(400, "额外请求头不是合法的 JSON");
        }
    }

    private AiProviderVo.ProviderVo toVo(AiProvider entity, AiProviderRuntime runtime) {
        var now = LocalDateTime.now();
        String status;
        if (!Boolean.TRUE.equals(entity.getEnabled())) {
            status = "DISABLED";
        } else if (runtime == null) {
            status = "OK";
        } else if (runtime.invalid()) {
            status = "INVALID";
        } else if (runtime.coolingUntil() != null && runtime.coolingUntil().isAfter(now)) {
            status = "COOLING";
        } else {
            status = "OK";
        }

        return new AiProviderVo.ProviderVo(
                entity.getCode(),
                entity.getName(),
                entity.getSessionHeader(),
                entity.getBaseUrl(),
                entity.getModel(),
                entity.getApiKey(),
                entity.getMaxConcurrency() == null ? 1 : entity.getMaxConcurrency(),
                entity.getHitRate() == null ? 50 : entity.getHitRate(),
                entity.getMaxOutputTokens(),
                entity.getCooldownSeconds(),
                entity.getExtraHeaders(),
                Boolean.TRUE.equals(entity.getEnabled()),
                entity.getRemark(),
                entity.getCreateTime(),
                runtime == null ? 0 : runtime.inflight(),
                status,
                runtime == null ? null : runtime.coolingUntil(),
                runtime == null ? null : runtime.lastUsed(),
                runtime == null ? null : runtime.lastError());
    }

    private AiProviderSnapshot toSnapshot(AiProvider entity) {
        return new AiProviderSnapshot(
                entity.getCode(),
                entity.getName(),
                entity.getSessionHeader(),
                entity.getBaseUrl(),
                entity.getModel(),
                entity.getApiKey(),
                entity.getMaxConcurrency(),
                entity.getHitRate(),
                entity.getMaxOutputTokens(),
                entity.getCooldownSeconds(),
                entity.getExtraHeaders(),
                entity.getEnabled());
    }

    private static Integer clamp(Integer value, int min, int max, int fallback) {
        var actual = value == null ? fallback : value;
        return Math.min(Math.max(actual, min), max);
    }

    private static String trim(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}