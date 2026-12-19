package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.dto.ResetPasswordRequest;
import com.anxun.safetyloop.dto.UserCreateRequest;
import com.anxun.safetyloop.dto.UserQuery;
import com.anxun.safetyloop.dto.UserStatusRequest;
import com.anxun.safetyloop.dto.UserUpdateRequest;
import com.anxun.safetyloop.service.SysUserService;
import com.anxun.safetyloop.vo.AdminUserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台管理端·用户管理。禁用用户后其所有未过期 token 立即失效（P0-2）。
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final SysUserService sysUserService;

    @GetMapping
    public Result<PageResult<AdminUserVO>> page(@Valid UserQuery query) {
        return Result.ok(sysUserService.page(query));
    }

    @PostMapping
    public Result<AdminUserVO> create(@Valid @RequestBody UserCreateRequest req) {
        return Result.ok(sysUserService.create(req));
    }

    @PutMapping("/{userId}")
    public Result<AdminUserVO> update(@PathVariable Long userId, @Valid @RequestBody UserUpdateRequest req) {
        return Result.ok(sysUserService.update(userId, req));
    }

    /** 启用/禁用。禁用 = 账号级 kill switch：旧 token 全部失效 */
    @PostMapping("/{userId}/status")
    public Result<Void> setStatus(@PathVariable Long userId, @Valid @RequestBody UserStatusRequest req) {
        sysUserService.setStatus(userId, req);
        return Result.ok();
    }

    @PostMapping("/{userId}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long userId, @Valid @RequestBody ResetPasswordRequest req) {
        sysUserService.resetPassword(userId, req);
        return Result.ok();
    }
}
