package com.thinkkit.sysModule.sysAi.application;

/**
 * 通道槽位租约（close 时归还信号量）
 */
public class AiProviderLease implements AutoCloseable {

    private final AiProviderRuntime runtime;
    private final String sessionKey;
    private boolean released;

    public AiProviderLease(AiProviderRuntime runtime, String sessionKey) {
        this.runtime = runtime;
        this.sessionKey = sessionKey;
    }

    public AiProviderRuntime runtime() {
        return runtime;
    }

    public AiProviderSnapshot provider() {
        return runtime.config();
    }

    public String sessionKey() {
        return sessionKey;
    }

    @Override
    public void close() {
        if (released) {
            return;
        }
        released = true;
        runtime.gate().release();
    }
}
