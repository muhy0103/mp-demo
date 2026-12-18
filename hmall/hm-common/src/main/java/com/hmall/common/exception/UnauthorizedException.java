package com.hmall.common.exception;

/**
 * 未登录 / 登录失效
 */
public class UnauthorizedException extends CommonException {

    private static final long serialVersionUID = 1L;

    public UnauthorizedException(String message) {
        super(message, 401);
    }

    public UnauthorizedException(String message, Throwable cause) {
        super(message, cause, 401);
    }
}
