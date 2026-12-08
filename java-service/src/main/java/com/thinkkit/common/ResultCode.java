package com.thinkkit.common;

import lombok.Getter;

@Getter
public enum ResultCode {

    SUCCESS(200, "success"),
    BAD_REQUEST(400, "bad request"),
    UNAUTHORIZED(401, "unauthorized"),
    FORBIDDEN(403, "forbidden"),
    NOT_FOUND(404, "resource not found"),
    METHOD_NOT_ALLOWED(405, "method not allowed"),
    INTERNAL_ERROR(500, "internal server error"),
    PARAM_ERROR(1001, "parameter error"),
    USER_NOT_FOUND(2001, "user not found"),
    USER_EXISTS(2002, "user already exists"),
    PASSWORD_ERROR(2003, "password error"),
    TOKEN_INVALID(3001, "token invalid"),
    TOKEN_EXPIRED(3002, "token expired"),
    FILE_TOO_LARGE(4001, "file size exceeds the limit");

    private final Integer code;
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
