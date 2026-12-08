package com.thinkkit.sysModule.sysAi.application.tools;

/**
 * 预期的参数错误：错误码与提示会原样回给模型，便于它自我纠正
 */
public class QueryValidationException extends RuntimeException {

    private final String code;
    private final String hint;

    public QueryValidationException(String code, String message) {
        this(code, message, null);
    }

    public QueryValidationException(String code, String message, String hint) {
        super(message);
        this.code = code;
        this.hint = hint;
    }

    public String code() {
        return code;
    }

    public String hint() {
        return hint;
    }
}
