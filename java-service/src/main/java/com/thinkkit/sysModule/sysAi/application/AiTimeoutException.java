package com.thinkkit.sysModule.sysAi.application;

/**
 * 模型调用超时
 */
public class AiTimeoutException extends RuntimeException {
    public AiTimeoutException(String message) {
        super(message);
    }
}
