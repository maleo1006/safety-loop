package com.anxun.safetyloop.vo;

import lombok.Data;

/**
 * POST /api/auth/login 的 data 节点，结构与《04-接口契约》3.1 一致：
 * { token, expiresIn, user: {...} }
 * 用户信息收进 user 节点，是为了和 GET /api/auth/me 的返回结构对齐（前端一套解析逻辑用两处）。
 */
@Data
public class LoginVO {

    private String token;

    /** 秒。用 Integer 而不是 Long，避免被全局 Long→String 序列化成字符串。 */
    private Integer expiresIn;

    private UserBriefVO user;
}
