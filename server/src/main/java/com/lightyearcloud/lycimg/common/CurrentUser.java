package com.lightyearcloud.lycimg.common;

import jakarta.servlet.http.HttpServletRequest;

/** 从请求上下文取当前登录用户与客户端 IP（由 AuthInterceptor 写入 userId）。 */
public final class CurrentUser {

    private CurrentUser() {}

    public static long id(HttpServletRequest request) {
        Object v = request.getAttribute("userId");
        if (v == null) {
            throw new BizException(4010, "未登录或登录已过期");
        }
        return (Long) v;
    }

    /** 兼容反向代理场景，优先取 X-Forwarded-For 首段。 */
    public static String ip(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}