package com.anxun.safetyloop.service;

import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.dto.ResetPasswordRequest;
import com.anxun.safetyloop.dto.UserCreateRequest;
import com.anxun.safetyloop.dto.UserQuery;
import com.anxun.safetyloop.dto.UserStatusRequest;
import com.anxun.safetyloop.dto.UserUpdateRequest;
import com.anxun.safetyloop.vo.AdminUserVO;

/**
 * 平台用户管理（仅平台管理员可用）。
 * 禁用用户会立刻使其所有未过期 token 失效（AuthInterceptor 每请求校验用户状态 + 清缓存）。
 */
public interface SysUserService {

    PageResult<AdminUserVO> page(UserQuery query);

    AdminUserVO create(UserCreateRequest req);

    AdminUserVO update(Long userId, UserUpdateRequest req);

    void setStatus(Long userId, UserStatusRequest req);

    void resetPassword(Long userId, ResetPasswordRequest req);
}
