package com.anxun.safetyloop.security;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 当前登录用户（从 token 解析出来）。
 * 注意：这里不携带角色——角色是"项目内"的，要查 ProjectMember 才知道。
 */
@Data
@AllArgsConstructor
public class LoginUser {

    private Long userId;

    private String username;
}
