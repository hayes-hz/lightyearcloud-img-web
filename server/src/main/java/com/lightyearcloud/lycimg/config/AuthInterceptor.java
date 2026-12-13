package com.lightyearcloud.lycimg.config;

import com.lightyearcloud.lycimg.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录拦截器：保护 /api/**（放行注册与登录）。
 * 解析 Authorization: Bearer <token>，将 userId 放入请求属性。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwt;

    public AuthInterceptor(JwtUtil jwt) {
        this.jwt = jwt;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return reject(response, "未登录或登录已过期");
        }
        try {
            long userId = jwt.verify(header.substring(7));
            request.setAttribute("userId", userId);
            return true;
        } catch (Exception e) {
            return reject(response, "登录令牌无效");
        }
    }

    /** 直接拼装统一响应 JSON，避免拦截器层引入序列化框架依赖。 */
    private boolean reject(HttpServletResponse response, String msg) throws Exception {
        Result<Void> body = Result.fail(4010, msg);
        String json = "{\"code\":" + body.getCode() + ",\"msg\":\"" + msg + "\",\"data\":null}";
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getOutputStream().write(json.getBytes(StandardCharsets.UTF_8));
        return false;
    }
}
