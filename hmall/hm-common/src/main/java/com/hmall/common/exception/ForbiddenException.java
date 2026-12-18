package com.hmall.common.exception;

/**
 * 无访问权限
 */
public class ForbiddenException extends CommonException {

    private static final long serialVersionUID = 1L;

    public ForbiddenException(String message) {
        super(message, 403);
    }

    public ForbiddenException(String message, Throwable cause) {
        super(message, cause, 403);
    }
}
