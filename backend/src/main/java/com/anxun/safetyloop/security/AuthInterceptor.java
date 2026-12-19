package com.anxun.safetyloop.security;

import com.anxun.safetyloop.cache.CacheService;
import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.entity.SysUser;
import com.anxun.safetyloop.mapper.SysUserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

/**
 * 认证拦截器：解析 Authorization: Bearer {token}，校验黑名单与用户状态，写入 UserContext。
 *
 * 三道检查，顺序固定：
 *   1. token 本身有效（签名 + 过期时间）
 *   2. token 未被拉黑（登出即时失效，走 CacheService）
 *   3. 用户仍然存在且启用（禁用账号的旧 token 立即失效——P0-2）
 *
 * 降级策略（v1.2，对齐《项目Review》P0-3）：
 *   - 黑名单校验 fail-CLOSED：缓存异常时拒绝请求（503），不再放行。
 *     撤销机制是安全边界，不能在依赖不可用时静默失效。
 *   - 用户状态快照 fail-open 到数据库：缓存只是减压手段，读不到就查库，
 *     正确性始终以库为准。禁用/启用账号时由管理端主动清缓存（最长 60 秒脏窗口）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String BLACKLIST_PREFIX = "auth:blacklist:";
    /** 用户状态快照：值格式 "1|1"（status|platformAdmin），TTL 60s */
    public static final String USER_SNAPSHOT_PREFIX = "auth:user:";
    private static final Duration USER_SNAPSHOT_TTL = Duration.ofSeconds(60);

    private final JwtUtil jwtUtil;
    private final CacheService cacheService;
    private final SysUserMapper sysUserMapper;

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

        SysUser user = loadUser(userId);
        if (user == null || user.getStatus() == null || user.getStatus() == 0) {
            throw new BizException(ResultCode.UNAUTHORIZED, "账号已被禁用或已删除，请联系管理员");
        }

        UserContext.set(new LoginUser(userId, username, user.getRealName(),
                user.getPlatformAdmin() != null && user.getPlatformAdmin() == 1));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    /**
     * 黑名单校验：fail-closed。
     * 缓存不可用时抛 503（CACHE_UNAVAILABLE），绝不降级放行——
     * "登出后的 token 在过期前仍可能被接受"这个口子在 v1.2 被正式关闭。
     */
    private boolean isBlacklisted(String token) {
        try {
            return cacheService.exists(BLACKLIST_PREFIX + token);
        } catch (Exception e) {
            log.error("缓存不可用，黑名单校验拒绝请求（fail-closed）: {}", e.getMessage());
            throw new BizException(ResultCode.CACHE_UNAVAILABLE);
        }
    }

    /**
     * 用户状态快照：cache-aside。
     * 命中 → 直接组装（不再查库）；未命中/缓存异常 → 查库并回填。
     * 缓存挂掉只影响性能，不影响正确性。
     */
    private SysUser loadUser(Long userId) {
        String key = USER_SNAPSHOT_PREFIX + userId;
        String cached = null;
        try {
            cached = cacheService.get(key);
        } catch (Exception e) {
            log.warn("用户快照缓存不可用，回退查库: {}", e.getMessage());
        }
        if (cached != null) {
            String[] parts = cached.split("\\|");
            SysUser u = new SysUser();
            u.setId(userId);
            u.setStatus(Integer.valueOf(parts[0]));
            u.setPlatformAdmin(Integer.valueOf(parts[1]));
            u.setRealName(parts.length > 2 ? parts[2] : null);
            return u;
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user != null && user.getStatus() != null && user.getStatus() == 1) {
            String snapshot = user.getStatus() + "|"
                    + (user.getPlatformAdmin() == null ? 0 : user.getPlatformAdmin()) + "|"
                    + (user.getRealName() == null ? "" : user.getRealName());
            try {
                cacheService.set(key, snapshot, USER_SNAPSHOT_TTL);
            } catch (Exception e) {
                log.warn("用户快照缓存写入失败（不影响本次请求）: {}", e.getMessage());
            }
        }
        return user;
    }
}
