package com.thinkkit.sysModule.sysAi.application;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 通道配置进程缓存（volatile 快照列表 + 单调递增版本号）
 */
@Component
public class AiProviderCache {

    private volatile List<AiProviderSnapshot> all = List.of();
    private final AtomicLong stamp = new AtomicLong();

    public List<AiProviderSnapshot> all() {
        return all;
    }

    public long stamp() {
        return stamp.get();
    }

    public void replace(List<AiProviderSnapshot> snapshots) {
        this.all = List.copyOf(snapshots);
        this.stamp.incrementAndGet();
    }
}
