package com.hmall.common.exception;

/**
 * 数据库异常
 */
public class DbException extends CommonException {

    private static final long serialVersionUID = 1L;

    public DbException(String message) {
        super(message, 500);
    }

    public DbException(String message, Throwable cause) {
        super(message, cause, 500);
    }
}
