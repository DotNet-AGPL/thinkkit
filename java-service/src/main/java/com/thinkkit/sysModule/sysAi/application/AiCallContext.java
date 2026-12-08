package com.thinkkit.sysModule.sysAi.application;

/**
 * 单次模型调用的追踪上下文：排队/拿到槽位回调、实际使用的通道与模型。
 */
public final class AiCallContext {

    private static final InheritableThreadLocal<Trace> CURRENT = new InheritableThreadLocal<>();

    private AiCallContext() {
    }

    public static Trace current() {
        return CURRENT.get();
    }

    public static Scope begin(Trace trace) {
        var previous = CURRENT.get();
        CURRENT.set(trace);
        return new Scope(previous);
    }

    /** 调用追踪 */
    public static final class Trace {
        private final String sessionKey;
        private Runnable onQueued;
        private Runnable onAcquired;
        private volatile boolean queuedNotified;
        private volatile boolean acquiredNotified;
        private volatile String providerCode;
        private volatile String model;

        public Trace(String sessionKey) {
            this.sessionKey = sessionKey;
        }

        public String sessionKey() {
            return sessionKey;
        }

        public Trace onQueued(Runnable callback) {
            this.onQueued = callback;
            return this;
        }

        public Trace onAcquired(Runnable callback) {
            this.onAcquired = callback;
            return this;
        }

        public void notifyQueued() {
            if (queuedNotified || onQueued == null) {
                return;
            }
            queuedNotified = true;
            onQueued.run();
        }

        public void notifyAcquired() {
            if (acquiredNotified || onAcquired == null) {
                return;
            }
            acquiredNotified = true;
            onAcquired.run();
        }

        public void use(String providerCode, String model) {
            this.providerCode = providerCode;
            this.model = model;
        }

        public String providerCode() {
            return providerCode;
        }

        public String model() {
            return model;
        }
    }

    public record Scope(Trace previous) implements AutoCloseable {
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
