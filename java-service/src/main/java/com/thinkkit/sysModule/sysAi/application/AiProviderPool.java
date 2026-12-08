package com.thinkkit.sysModule.sysAi.application;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysAi.config.AiProperties;
import com.thinkkit.sysModule.sysAi.domain.AiProviderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * 模型通道池：按通道并发上限调度，池满则排队等待（不设全局并发上限）。
 * <p>选路：会话粘性优先（保缓存命中）→ 有空位的通道里按命中权重加权随机。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiProviderPool {

    private static final int POLL_MILLIS = 100;
    private static final int STICKY_LIMIT = 500;
    private static final long MAX_WAIT_MILLIS = 300_000L;

    private final AiClientFactory clientFactory;
    private final AiProviderCache cache;
    private final AiProviderRepository repository;
    private final AiProperties properties;

    private final Object sync = new Object();
    private final Map<String, AiProviderRuntime> runtimes = new HashMap<>();
    private final ConcurrentHashMap<String, String> sticky = new ConcurrentHashMap<>();
    private final Semaphore initGate = new Semaphore(1);
    private long stamp = -1;

    /** 是否存在可用的通道配置（缓存为空时先查库补上） */
    public boolean hasAvailable() {
        ensureLoaded();
        sync();
        return cache.all().stream().anyMatch(this::ready);
    }

    /** 取一个通道槽位：池满时排队等待 */
    public AiProviderLease acquire(String sessionKey) {
        return acquire(sessionKey, java.util.Set.of());
    }

    /** 取一个通道槽位（可排除本次调用已失败的通道，确保故障时真正换一个） */
    public AiProviderLease acquire(String sessionKey, java.util.Set<String> excludedCodes) {
        ensureLoaded();
        if (cache.all().stream().noneMatch(this::ready)) {
            throw new BusinessException(503, "AI 未配置模型通道");
        }

        var deadline = System.currentTimeMillis() + MAX_WAIT_MILLIS;

        while (true) {
            sync();

            var runtime = pick(sessionKey, excludedCodes);
            if (runtime != null && runtime.gate().tryAcquire()) {
                runtime.lastUsed(LocalDateTime.now());
                var trace = AiCallContext.current();
                if (trace != null) {
                    trace.notifyAcquired();
                }
                return new AiProviderLease(runtime, sessionKey);
            }

            if (allUnusable()) {
                throw new BusinessException(503, "AI 通道凭据全部失效，请到“AI 模型配置”更新 Key 或新增通道");
            }

            var trace = AiCallContext.current();
            if (trace != null) {
                trace.notifyQueued();
            }

            if (System.currentTimeMillis() > deadline) {
                throw new BusinessException(503, "AI 通道繁忙，请稍后重试");
            }

            try {
                Thread.sleep(POLL_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AiCanceledException();
            }
        }
    }

    /** 调用成功：记录会话粘性 */
    public void reportSuccess(AiProviderLease lease) {
        var runtime = lease.runtime();
        runtime.lastError(null);

        if (lease.sessionKey() == null || lease.sessionKey().isBlank()) {
            return;
        }

        if (sticky.size() >= STICKY_LIMIT) {
            sticky.clear();
        }
        sticky.put(lease.sessionKey(), runtime.config().code());
    }

    /** 调用失败：按类型标记冷却 / 失效 */
    public void reportFailure(AiProviderLease lease, AiProviderFailure failure, String message) {
        var runtime = lease.runtime();
        runtime.lastError(truncate(message, 200));

        switch (failure) {
            case MISCONFIGURED, QUOTA -> runtime.coolingUntil(
                    LocalDateTime.now().plusSeconds(cooldownSeconds(runtime.config())));
            case UNAUTHORIZED -> runtime.invalid(true);
            default -> {
                // TRANSIENT / FATAL 不改变通道状态
            }
        }

        log.warn("AI 通道调用失败 code={} kind={} message={}",
                runtime.config().code(), failure, truncate(message, 200));
    }

    /** 运行态快照（管理页展示在途/冷却） */
    public List<AiProviderRuntime> snapshot() {
        sync();
        synchronized (sync) {
            return new ArrayList<>(runtimes.values());
        }
    }

    /** 释放会话粘性（通道停用/删除时调用） */
    public void forgetSticky(String providerCode) {
        sticky.entrySet().removeIf(entry -> entry.getValue().equals(providerCode));
    }

    /** 手动重载：从库重新读取并递增版本号 */
    public void reload() {
        loadFromDb();
    }

    // ==================== 选路 ====================

    private AiProviderRuntime pick(String sessionKey, java.util.Set<String> excludedCodes) {
        List<AiProviderRuntime> all;
        synchronized (sync) {
            all = runtimes.values().stream()
                    .filter(r -> ready(r.config()) && !r.invalid())
                    .toList();
        }

        if (all.isEmpty()) {
            return null;
        }

        // 优先跳过本次调用已失败的通道；全部被排除时回退到全量（避免无通道可用时干等）
        var eligible = excludedCodes == null || excludedCodes.isEmpty()
                ? all
                : all.stream().filter(r -> !excludedCodes.contains(r.config().code())).toList();
        var poolForPick = eligible.isEmpty() ? all : eligible;

        var now = LocalDateTime.now();
        var readyNow = poolForPick.stream()
                .filter(r -> r.coolingUntil() == null || !r.coolingUntil().isAfter(now))
                .toList();

        // 全部在冷却：忽略冷却继续尝试，避免永久排队
        var candidates = readyNow.isEmpty() ? poolForPick : readyNow;

        if (sessionKey != null && !sessionKey.isBlank()) {
            var stickyCode = sticky.get(sessionKey);
            if (stickyCode != null) {
                var matched = candidates.stream()
                        .filter(r -> r.config().code().equals(stickyCode))
                        .findFirst()
                        .orElse(null);
                if (matched != null && matched.hasSlot()) {
                    return matched;
                }
            }
        }

        var withSlot = candidates.stream().filter(AiProviderRuntime::hasSlot).toList();
        return withSlot.isEmpty() ? null : weighted(withSlot);
    }

    private static AiProviderRuntime weighted(List<AiProviderRuntime> items) {
        var total = items.stream().mapToInt(r -> clamp(r.config().hitRate(), 1, 100)).sum();
        var roll = ThreadLocalRandom.current().nextInt(1, total + 1);

        for (var item : items) {
            roll -= clamp(item.config().hitRate(), 1, 100);
            if (roll <= 0) {
                return item;
            }
        }
        return items.get(items.size() - 1);
    }

    private boolean allUnusable() {
        synchronized (sync) {
            return !runtimes.isEmpty() && runtimes.values().stream().allMatch(AiProviderRuntime::invalid);
        }
    }

    // ==================== 配置同步 ====================

    private void ensureLoaded() {
        if (!cache.all().isEmpty()) {
            return;
        }

        try {
            if (!initGate.tryAcquire(5, TimeUnit.SECONDS)) {
                return;
            }
            try {
                if (cache.all().isEmpty()) {
                    loadFromDb();
                }
            } finally {
                initGate.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiCanceledException();
        }
    }

    private void loadFromDb() {
        try {
            var snapshots = repository.findAllCurrent().stream()
                    .map(this::toSnapshot)
                    .toList();
            cache.replace(snapshots);
        } catch (Exception ex) {
            log.error("加载 AI 模型配置失败", ex);
        }
    }

    private AiProviderSnapshot toSnapshot(com.thinkkit.sysModule.sysAi.domain.AiProvider entity) {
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

    /** 配置版本变化时重建运行态（容量不变的通道复用信号量，避免打断在途请求） */
    private void sync() {
        var current = cache.stamp();
        if (current == stamp) {
            return;
        }

        synchronized (sync) {
            if (current == stamp) {
                return;
            }

            var next = new HashMap<String, AiProviderRuntime>();

            for (var config : cache.all()) {
                if (!ready(config)) {
                    continue;
                }

                var capacity = clamp(config.maxConcurrency(), 1, 32);
                var existing = runtimes.get(config.code());

                if (existing != null && existing.capacity() == capacity) {
                    if (existing.fingerprint().equals(config.fingerprint())) {
                        // 只是权重/冷却/输出预算变了：保留客户端，不打断在途请求
                        existing.config(config);
                        next.put(config.code(), existing);
                        continue;
                    }

                    try {
                        existing.rebuild(config, clientFactory.createChat(config), clientFactory.createStream(config));
                        next.put(config.code(), existing);
                    } catch (Exception ex) {
                        log.error("重建 AI 通道客户端失败 code={}", config.code(), ex);
                    }
                    continue;
                }

                try {
                    next.put(config.code(), new AiProviderRuntime(
                            config, capacity, clientFactory.createChat(config), clientFactory.createStream(config)));
                } catch (Exception ex) {
                    log.error("创建 AI 通道客户端失败 code={}", config.code(), ex);
                }
            }

            runtimes.clear();
            runtimes.putAll(next);
            stamp = current;
        }
    }

    private boolean ready(AiProviderSnapshot config) {
        return Boolean.TRUE.equals(config.enabled()) && config.isReady();
    }

    /** 冷却秒数（通道可覆盖全局默认，限制在 1-3600） */
    private int cooldownSeconds(AiProviderSnapshot config) {
        var value = config.cooldownSeconds() != null ? config.cooldownSeconds() : properties.getCooldownSeconds();
        return clamp(value == null ? 60 : value, 1, 3600);
    }

    private static int clamp(Integer value, int min, int max) {
        var actual = value == null ? min : value;
        return Math.min(Math.max(actual, min), max);
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
