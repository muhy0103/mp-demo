package com.hmall.common.utils;

/**
 * 当前登录用户上下文（ThreadLocal）
 */
public class UserContext {

    private static final ThreadLocal<Long> TL = new ThreadLocal<>();

    /**
     * 保存当前登录用户 id
     */
    public static void setUser(Long userId) {
        TL.set(userId);
    }

    /**
     * 获取当前登录用户 id
     */
    public static Long requireUser() {
        Long id = getUser();
        if (id == null) {
            throw new com.hmall.common.exception.UnauthorizedException("请先登录");
        }
        return id;
    }

    public static Long getUser() {
        return TL.get();
    }

    /**
     * 移除当前登录用户信息，避免线程复用导致数据串号
     */
    public static void removeUser() {
        TL.remove();
    }
}
