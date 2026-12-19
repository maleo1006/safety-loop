package com.anxun.safetyloop.security;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 当前请求的登录用户。由 AuthInterceptor 在鉴权通过后写入 UserContext。
 *
 * 注意：这里不携带项目角色——角色是"项目内"的，要查 ProjectMember 才知道。
 * platformAdmin 是全局身份（来自 sys_user.platform_admin），鉴权时从库（或短缓存）读取，
 * 不是 token 里的自声明，所以禁用/降权后最长 60 秒内生效（见 AuthInterceptor 用户快照缓存）。
 */
@Data
@AllArgsConstructor
public class LoginUser {

    private Long userId;

    private String username;

    /** 展示用姓名 */
    private String realName;

    /** 1 = 平台管理员（可跨项目只读，不授予项目内写权限） */
    private Boolean platformAdmin;
}
