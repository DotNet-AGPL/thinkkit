package com.thinkkit.sysModule.sysAi.application;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;

import java.time.LocalDateTime;
import java.util.concurrent.Semaphore;

/**
 * 单个模型通道的运行态（进程内）：配置快照 + 并发信号量 + 冷却/失效标记
 */
public class AiProviderRuntime {

    private volatile AiProviderSnapshot config;
    private volatile String fingerprint;
    private final int capacity;
    private final Semaphore gate;
    private volatile ChatModel chatModel;
    private volatile StreamingChatModel streamModel;
    private volatile LocalDateTime coolingUntil;
    private volatile LocalDateTime lastUsed;
    private volatile String lastError;
    private volatile boolean invalid;

    public AiProviderRuntime(AiProviderSnapshot config, int capacity,
                             ChatModel chatModel, StreamingChatModel streamModel) {
        this.config = config;
        this.capacity = capacity;
        this.gate = new Semaphore(capacity, true);
        this.chatModel = chatModel;
        this.streamModel = streamModel;
        this.fingerprint = config.fingerprint();
    }

    public AiProviderSnapshot config() {
        return config;
    }

    public void config(AiProviderSnapshot config) {
        this.config = config;
    }

    public String fingerprint() {
        return fingerprint;
    }

    public int capacity() {
        return capacity;
    }

    public Semaphore gate() {
        return gate;
    }

    public ChatModel chatModel() {
        return chatModel;
    }

    public StreamingChatModel streamModel() {
        return streamModel;
    }

    public boolean hasSlot() {
        return gate.availablePermits() > 0;
    }

    public int inflight() {
        return capacity - gate.availablePermits();
    }

    public LocalDateTime coolingUntil() {
        return coolingUntil;
    }

    public void coolingUntil(LocalDateTime coolingUntil) {
        this.coolingUntil = coolingUntil;
    }

    public LocalDateTime lastUsed() {
        return lastUsed;
    }

    public void lastUsed(LocalDateTime lastUsed) {
        this.lastUsed = lastUsed;
    }

    public String lastError() {
        return lastError;
    }

    public void lastError(String lastError) {
        this.lastError = lastError;
    }

    public boolean invalid() {
        return invalid;
    }

    public void invalid(boolean invalid) {
        this.invalid = invalid;
    }

    /** 连接参数变更后就地重建客户端：复用信号量（不打断在途请求），并清掉失效/冷却状态 */
    public void rebuild(AiProviderSnapshot config, ChatModel chatModel, StreamingChatModel streamModel) {
        this.config = config;
        this.chatModel = chatModel;
        this.streamModel = streamModel;
        this.fingerprint = config.fingerprint();
        this.invalid = false;
        this.coolingUntil = null;
        this.lastError = null;
    }
}
