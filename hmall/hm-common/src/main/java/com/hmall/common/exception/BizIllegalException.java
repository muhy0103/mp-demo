package com.hmall.common.exception;

/**
 * 业务参数非法
 */
public class BizIllegalException extends CommonException {

    private static final long serialVersionUID = 1L;

    public BizIllegalException(String message) {
        super(message, 400);
    }

    public BizIllegalException(String message, Throwable cause) {
        super(message, cause, 400);
    }
}
