package com.hmall.common.exception;

/**
 * 请求参数错误
 */
public class BadRequestException extends CommonException {

    private static final long serialVersionUID = 1L;

    public BadRequestException(String message) {
        super(message, 400);
    }

    public BadRequestException(String message, Throwable cause) {
        super(message, cause, 400);
    }
}
