package com.hmall.common.interceptor;

import cn.hutool.core.util.StrUtil;
import com.hmall.common.utils.UserContext;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 从请求头 user-info 中读取当前登录用户 id，写入 UserContext。
 *
 * <p>网关校验登录令牌后传入用户 ID，Feign 在后续服务调用中继续传递。</p>
 */
public class UserInfoInterceptor implements HandlerInterceptor {

    public static final String USER_INFO_HEADER = "user-info";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String userInfo = request.getHeader(USER_INFO_HEADER);
        if (StrUtil.isNotBlank(userInfo)) {
            try {
                UserContext.setUser(Long.valueOf(userInfo));
            } catch (NumberFormatException e) {
                UserContext.removeUser();
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.removeUser();
    }
}
