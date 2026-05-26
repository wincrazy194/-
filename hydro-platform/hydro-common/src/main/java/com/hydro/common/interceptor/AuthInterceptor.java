package com.hydro.common.interceptor;

import com.hydro.common.context.UserContext;
import com.hydro.common.service.RedisService;
import com.hydro.common.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;
    private final RedisService redisService;

    public AuthInterceptor(JwtUtils jwtUtils, RedisService redisService) {
        this.jwtUtils = jwtUtils;
        this.redisService = redisService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        // WebSocket 握手请求无需鉴权
        if (uri.startsWith("/ws/") || uri.startsWith("/api/ws/")) {
            return true;
        }

        String token = request.getHeader("Authorization");

        if (StringUtils.hasText(token) && token.startsWith("Bearer ")) {
            token = token.substring(7);

            // 检查 Token 是否已被加入黑名单（用户已登出）
            if (redisService.hasKey("token:blacklist:" + token)) {
                response.setContentType("application/json;charset=utf-8");
                response.getWriter().write("{\"code\":401, \"msg\":\"Token has been revoked\"}");
                return false;
            }

            UserContext.LoginUser loginUser = jwtUtils.parseToken(token);
            if (loginUser != null) {
                UserContext.set(loginUser);
                return true;
            }
        }

        response.setContentType("application/json;charset=utf-8");
        response.getWriter().write("{\"code\":401, \"msg\":\"Unauthorized: Token is missing or invalid\"}");
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 清理 ThreadLocal 防止内存泄漏
        UserContext.remove();
    }
}
