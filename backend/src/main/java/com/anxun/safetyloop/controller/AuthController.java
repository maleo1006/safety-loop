package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.cache.CacheService;
import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.dto.LoginRequest;
import com.anxun.safetyloop.security.AuthInterceptor;
import com.anxun.safetyloop.security.JwtUtil;
import com.anxun.safetyloop.service.AuthService;
import com.anxun.safetyloop.vo.LoginVO;
import com.anxun.safetyloop.vo.MeVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CacheService cacheService;
    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    @GetMapping("/me")
    public Result<MeVO> me() {
        return Result.ok(authService.me());
    }

    /**
     * 登出：把 token 丢进黑名单，到期自然失效。
     * 这就是为什么需要 CacheService 的 TTL 能力——Redis 版本是 SETEX。
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);
            try {
                cacheService.set(AuthInterceptor.BLACKLIST_PREFIX + token, "1",
                        Duration.ofSeconds(jwtUtil.getExpireSeconds()));
            } catch (Exception e) {
                // 缓存不可用时登出无法立即失效，token 仍在过期时间内有效（已知限制，见 docs/07）
                log.warn("登出写黑名单失败（缓存不可用）: {}", e.getMessage());
            }
        }
        return Result.ok();
    }
}
