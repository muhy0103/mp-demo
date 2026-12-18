package com.hmall.common.exception;

import lombok.Getter;

/**
 * 通用业务异常
 */
@Getter
public class CommonException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int code;

    public CommonException(String message, int code) {
        super(message);
        this.code = code;
    }

    public CommonException(String message, Throwable cause, int code) {
        super(message, cause);
        this.code = code;
    }
}
