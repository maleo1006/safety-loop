package com.anxun.safetyloop.service.impl;

import com.anxun.safetyloop.cache.CacheService;
import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.dto.ResetPasswordRequest;
import com.anxun.safetyloop.dto.UserCreateRequest;
import com.anxun.safetyloop.dto.UserQuery;
import com.anxun.safetyloop.dto.UserStatusRequest;
import com.anxun.safetyloop.dto.UserUpdateRequest;
import com.anxun.safetyloop.entity.SysUser;
import com.anxun.safetyloop.mapper.SysUserMapper;
import com.anxun.safetyloop.permission.ProjectPermissionService;
import com.anxun.safetyloop.security.AuthInterceptor;
import com.anxun.safetyloop.security.UserContext;
import com.anxun.safetyloop.service.AuditService;
import com.anxun.safetyloop.service.SysUserService;
import com.anxun.safetyloop.vo.AdminUserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    private final SysUserMapper sysUserMapper;
    private final ProjectPermissionService permission;
    private final CacheService cacheService;
    private final AuditService auditService;

    @Override
    public PageResult<AdminUserVO> page(UserQuery query) {
        permission.requirePlatformAdmin();
        Page<AdminUserVO> page = new Page<>(query.pageNumOrDefault(), query.pageSizeOrDefault());
        return PageResult.of(sysUserMapper.selectUserPage(page, query));
    }

    @Override
    public AdminUserVO create(UserCreateRequest req) {
        permission.requirePlatformAdmin();

        Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getUsername()));
        if (count > 0) {
            throw new BizException(ResultCode.USERNAME_EXISTS);
        }

        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        user.setPassword(ENCODER.encode(req.getPassword()));
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setJobTitle(req.getJobTitle());
        user.setStatus(1);
        user.setPlatformAdmin(req.getPlatformAdmin() == null ? 0 : req.getPlatformAdmin());
        sysUserMapper.insert(user);

        auditService.record(null, "AUTH", "USER_CREATE", user.getId(),
                Map.of("username", req.getUsername(), "platformAdmin", user.getPlatformAdmin()));
        log.info("创建用户 userId={} username={} operator={}",
                user.getId(), req.getUsername(), UserContext.getUserId());
        return toVO(sysUserMapper.selectById(user.getId()));
    }

    @Override
    public AdminUserVO update(Long userId, UserUpdateRequest req) {
        permission.requirePlatformAdmin();
        SysUser user = requireUser(userId);

        LambdaUpdateWrapper<SysUser> update = new LambdaUpdateWrapper<>();
        update.eq(SysUser::getId, userId);
        if (req.getRealName() != null) {
            update.set(SysUser::getRealName, req.getRealName());
        }
        if (req.getPhone() != null) {
            update.set(SysUser::getPhone, req.getPhone());
        }
        if (req.getJobTitle() != null) {
            update.set(SysUser::getJobTitle, req.getJobTitle());
        }
        if (req.getPlatformAdmin() != null) {
            checkNotLastPlatformAdmin(userId);
            update.set(SysUser::getPlatformAdmin, req.getPlatformAdmin());
        }
        sysUserMapper.update(null, update);

        // 平台身份变更要清用户快照缓存，60 秒内全局生效
        if (req.getPlatformAdmin() != null) {
            cacheService.delete(AuthInterceptor.USER_SNAPSHOT_PREFIX + userId);
        }

        Map<String, Object> detail = new HashMap<>();
        detail.put("realName", s(req.getRealName()));
        detail.put("platformAdmin", req.getPlatformAdmin() == null ? "-" : req.getPlatformAdmin());
        auditService.record(null, "AUTH", "USER_UPDATE", userId, detail);
        return toVO(sysUserMapper.selectById(userId));
    }

    @Override
    public void setStatus(Long userId, UserStatusRequest req) {
        permission.requirePlatformAdmin();
        SysUser user = requireUser(userId);
        int target = req.getStatus();

        if (target == 0) {
            if (userId.equals(permission.currentUserId())) {
                throw new BizException(ResultCode.NO_PERMISSION, "不能禁用自己");
            }
            // 禁用一个平台管理员 = 平台失去他的管理能力，同样要做"最后一个"守卫
            if (user.getPlatformAdmin() != null && user.getPlatformAdmin() == 1) {
                checkNotLastPlatformAdmin(userId);
            }
        }

        LambdaUpdateWrapper<SysUser> update = new LambdaUpdateWrapper<>();
        update.eq(SysUser::getId, userId).set(SysUser::getStatus, target);
        sysUserMapper.update(null, update);

        // P0-2 配套：清用户快照缓存 → 拦截器下一次查库 → 禁用立即生效（该用户 token 全部 401）
        cacheService.delete(AuthInterceptor.USER_SNAPSHOT_PREFIX + userId);

        auditService.record(null, "AUTH", target == 1 ? "USER_ENABLE" : "USER_DISABLE", userId, null);
        log.info("用户状态变更 userId={} status={} operator={}", userId, target, permission.currentUserId());
    }

    @Override
    public void resetPassword(Long userId, ResetPasswordRequest req) {
        permission.requirePlatformAdmin();
        requireUser(userId);

        LambdaUpdateWrapper<SysUser> update = new LambdaUpdateWrapper<>();
        update.eq(SysUser::getId, userId)
                .set(SysUser::getPassword, ENCODER.encode(req.getNewPassword()));
        sysUserMapper.update(null, update);

        auditService.record(null, "AUTH", "USER_RESET_PASSWORD", userId, null);
    }

    /** 摘除/禁用平台管理员前，确认还剩至少一个启用的平台管理员，否则平台会失去管理入口 */
    private void checkNotLastPlatformAdmin(Long userId) {
        Long others = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPlatformAdmin, 1)
                .eq(SysUser::getStatus, 1)
                .ne(SysUser::getId, userId));
        if (others == 0) {
            throw new BizException(ResultCode.NO_PERMISSION, "不能摘除或禁用最后一个启用的平台管理员");
        }
    }

    private SysUser requireUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.USER_NOT_EXIST);
        }
        return user;
    }

    private AdminUserVO toVO(SysUser user) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setPhone(user.getPhone());
        vo.setJobTitle(user.getJobTitle());
        vo.setStatus(user.getStatus());
        vo.setPlatformAdmin(user.getPlatformAdmin());
        vo.setCreatedAt(user.getCreatedAt());
        return vo;
    }

    private String s(Object v) {
        return v == null ? "" : String.valueOf(v);
    }
}
