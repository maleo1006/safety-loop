package com.anxun.safetyloop.service;

import com.anxun.safetyloop.dto.LoginRequest;
import com.anxun.safetyloop.vo.LoginVO;
import com.anxun.safetyloop.vo.MeVO;

/**
 * 认证服务接口。只定义"能做什么"，不关心"怎么做"。
 * 实现见 {@link com.anxun.safetyloop.service.impl.AuthServiceImpl}。
 */
public interface AuthService {

    /**
     * 账号密码登录。
     *
     * @param req 登录请求（username / password）
     * @return token + 有效期 + 用户简要信息
     */
    LoginVO login(LoginRequest req);

    /**
     * 当前用户信息 + 所属项目及项目内角色。身份从 token 解析，不信任前端传值。
     */
    MeVO me();
}
