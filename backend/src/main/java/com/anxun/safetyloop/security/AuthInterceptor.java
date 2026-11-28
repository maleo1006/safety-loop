package com.anxun.safetyloop.security;

import com.anxun.safetyloop.cache.CacheService;
import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 认证拦截器：解析 Authorization: Bearer {token}，写入 UserContext。
 * 黑名单校验走 CacheService（本地内存 / 上线 Redis），实现登出立即失效。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String BLACKLIST_PREFIX = "auth:blacklist:";

    private final JwtUtil jwtUtil;
    private final CacheService cacheService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        String token = header.substring(7);
        if (isBlacklisted(token)) {
            throw new BizException(ResultCode.TOKEN_EXPIRED);
        }
        Claims claims = jwtUtil.parse(token);
        if (claims == null) {
            throw new BizException(ResultCode.TOKEN_EXPIRED);
        }
        Long userId = Long.valueOf(claims.getSubject());
        String username = claims.get("username", String.class);
        UserContext.set(new LoginUser(userId, username));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    /**
     * 黑名单校验的降级策略。
     *
     * 背景：拦截器对每个请求都查一次缓存，缓存（Redis）一挂，所有接口连带鉴权一起失败——
     * 2026-11-13 实测就出现过：Redis 不可达时 /me 返回 90001，登录成功但后续全挂。
     *
     * 决定：缓存异常时降级放行，只记 warn 日志。
     * 依据：黑名单只负责"登出后提前失效"，token 自身仍有签名校验 + 2 小时过期兜底，
     * 不是唯一的安全边界。可用性优先。
     *
     * 代价（记录在案）：Redis 挂掉期间，已登出的 token 在过期前仍可能被接受。
     * 上线后由 W6 的监控告警覆盖这个窗口。
     */
    private boolean isBlacklisted(String token) {
        try {
            return cacheService.exists(BLACKLIST_PREFIX + token);
        } catch (Exception e) {
            log.warn("缓存不可用，黑名单校验降级放行: {}", e.getMessage());
            return false;
        }
    }
}
