package com.anxun.safetyloop.security;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.entity.SysUser;
import com.anxun.safetyloop.mapper.ProjectMemberMapper;
import com.anxun.safetyloop.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 项目内权限校验的唯一入口。
 *
 * 全项目规矩：任何"针对某个项目下数据"的接口，第一件事就是调这里，不允许自己在 Service 里
 * 拼一段 if 判断。原因很实际——散落的判断一定会漏，而漏掉的那一个就是线上越权事故。
 *
 * 两条路，别混用：
 *   requireReadAccess —— 读数据。项目成员 或 平台管理员 都可过（管理员返回 null，表示无项目内角色）
 *   requireMember / requireRole —— 写数据。**平台管理员不豁免**，必须是项目成员且角色相符
 *
 * 这个分界是刻意的：平台管理员用来"看全局、做审计"；一旦允许它绕过项目角色去派发/验收，
 * 权限模型就形同虚设，出了安全事故也没人担责。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectAuthHelper {

    private final ProjectMemberMapper projectMemberMapper;
    private final SysUserMapper sysUserMapper;

    /**
     * 读校验：成员直接返回成员记录；平台管理员返回 null（无项目内角色）并记 info 日志；
     * 其余一律 20003。
     */
    public ProjectMember requireReadAccess(Long projectId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        ProjectMember member = projectMemberMapper.findMember(userId, projectId);
        if (member != null) {
            return member;
        }
        if (isPlatformAdmin(userId)) {
            log.info("平台管理员读取项目 projectId={} userId={}", projectId, userId);
            return null;
        }
        log.warn("越权拦截(读): userId={} 既不是项目 projectId={} 成员，也不是平台管理员", userId, projectId);
        throw new BizException(ResultCode.NO_PERMISSION, "您不是该项目成员");
    }

    /**
     * 写校验：必须是该项目成员。平台管理员也挡。
     */
    public ProjectMember requireMember(Long projectId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        ProjectMember member = projectMemberMapper.findMember(userId, projectId);
        if (member == null) {
            log.warn("越权拦截(写): userId={} 不是项目 projectId={} 的成员", userId, projectId);
            throw new BizException(ResultCode.NO_PERMISSION, "您不是该项目成员");
        }
        return member;
    }

    /**
     * 写校验 + 角色限定。
     */
    public ProjectMember requireRole(Long projectId, String... allowedRoles) {
        ProjectMember member = requireMember(projectId);
        if (allowedRoles == null || allowedRoles.length == 0) {
            return member;
        }
        for (String role : allowedRoles) {
            if (role.equals(member.getRoleCode())) {
                return member;
            }
        }
        log.warn("角色不足: userId={} projectId={} role={} 要求={}",
                UserContext.getUserId(), projectId, member.getRoleCode(), String.join("/", allowedRoles));
        throw new BizException(ResultCode.NO_PERMISSION, "当前角色无权执行该操作");
    }

    /** 只读场景取角色，不校验。 */
    public String roleOf(Long projectId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return null;
        }
        ProjectMember member = projectMemberMapper.findMember(userId, projectId);
        return member == null ? null : member.getRoleCode();
    }

    public boolean isCurrentUserPlatformAdmin() {
        Long userId = UserContext.getUserId();
        return userId != null && isPlatformAdmin(userId);
    }

    /**
     * 主键查一次 sys_user（走主键索引，成本很低）。
     * 请求量上来后把结果放进 CacheService 缓存 5 分钟即可，方法签名不用变。
     */
    private boolean isPlatformAdmin(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        return user != null && user.getPlatformAdmin() != null && user.getPlatformAdmin() == 1;
    }
}
