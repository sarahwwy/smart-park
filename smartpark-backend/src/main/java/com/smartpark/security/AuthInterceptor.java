package com.smartpark.security;

import com.smartpark.common.exception.BizException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authHeader = request.getHeader("Authorization");
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            throw new BizException(401, "未登录或 Token 缺失");
        }
        String token = authHeader.substring(7);
        try {
            Claims claims = jwtTokenProvider.parseToken(token);
            Long userId = Long.valueOf(claims.getSubject());
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);

            if (request.getRequestURI().startsWith("/api/admin/") && !"ADMIN".equalsIgnoreCase(role)) {
                throw new BizException(403, "无管理端访问权限");
            }
            UserContext.set(new UserContext.LoginUser(userId, username, role));
            return true;
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BizException(401, "Token 无效或已过期");
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
