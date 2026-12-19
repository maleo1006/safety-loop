package com.anxun.safetyloop.permission;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.common.RoleNames;
import com.anxun.safetyloop.entity.Project;
import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.mapper.ProjectMapper;
import com.anxun.safetyloop.mapper.ProjectMemberMapper;
import com.anxun.safetyloop.security.LoginUser;
import com.anxun.safetyloop.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 项目权限判定唯一入口（P1-2 / P1-5，《项目Review》推荐的三层权限模型落地）。
 *
 * 三层模型：
 *   1. 身份 Identity      —— 是否登录、账号是否启用、是否平台管理员（AuthInterceptor 已在每请求校验）
 *   2. 项目角色 ProjectRole —— requireReadAccess / requireMember / requireRole
 *   3. 数据范围 DataScope  —— scopeOf()：SQL 行级过滤的依据
 *
 * 判断顺序（P1-5，固定不可乱）：
 *   先项目存在性（404）→ 再成员/角色（403/409）→ 最后算 DataScope。
 *   不存在就 404，存在但没权限就 403，别让"无权限"掩盖"不存在"。
 *
 * 读写分界（刻意的，见 docs/04 §1.9）：
 *   读：项目成员 或 平台管理员（管理员返回 null，表示无项目内角色）
 *   写：必须是项目成员且角色相符，**平台管理员不豁免**——
 *   管理员看全局管台账；现场动作（派发/整改/复查/作废）必须由项目班子签字担责。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectPermissionService {

    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;

    // ==================== 身份层 ====================

    public boolean isPlatformAdmin() {
        LoginUser user = UserContext.get();
        return user != null && Boolean.TRUE.equals(user.getPlatformAdmin());
    }

    /** 平台管理员专属操作（建项目、管用户、成员分配、审计查询等）。 */
    public void requirePlatformAdmin() {
        if (!isPlatformAdmin()) {
            throw new BizException(ResultCode.NO_PERMISSION, "仅平台管理员可执行该操作");
        }
    }

    public Long currentUserId() {
        LoginUser user = UserContext.get();
        return user == null ? null : user.getUserId();
    }

    // ==================== 项目存在性（永远先于权限判断） ====================

    public Project requireProject(Long projectId) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BizException(ResultCode.PROJECT_NOT_FOUND);
        }
        return project;
    }

    // ==================== 角色层 ====================

    /**
     * 读校验：项目成员返回成员记录；平台管理员返回 null（能看，但无项目内角色）；其余 403。
     * 内部先确认项目存在（404 优先于 403）。
     */
    public ProjectMember requireReadAccess(Long projectId) {
        requireProject(projectId);
        return doRequireReadAccess(projectId);
    }

    public ProjectMember requireReadAccess(Project project) {
        return doRequireReadAccess(project.getId());
    }

    /**
     * 写校验：必须是该项目在岗成员。平台管理员也挡（读放行、写不豁免）。
     */
    public ProjectMember requireMember(Long projectId) {
        requireProject(projectId);
        return doRequireMember(projectId);
    }

    public ProjectMember requireMember(Project project) {
        return doRequireMember(project.getId());
    }

    /**
     * 写校验 + 角色限定。allowedRoles 为空等价于 requireMember。
     */
    public ProjectMember requireRole(Long projectId, String... allowedRoles) {
        ProjectMember member = requireMember(projectId);
        return checkRole(member, projectId, allowedRoles);
    }

    public ProjectMember requireRole(Project project, String... allowedRoles) {
        ProjectMember member = doRequireMember(project.getId());
        return checkRole(member, project.getId(), allowedRoles);
    }

    /** 只读场景取角色，不校验。非成员/未登录返回 null。 */
    public String roleOf(Long projectId) {
        Long userId = currentUserId();
        if (userId == null) {
            return null;
        }
        ProjectMember member = projectMemberMapper.findMember(userId, projectId);
        return member == null ? null : member.getRoleCode();
    }

    // ==================== 数据范围层 ====================

    /**
     * 由成员记录推导数据范围。
     * member == null 表示平台管理员的只读监督视图 → PROJECT_ALL（查询可见，但无任何写动作）。
     * TEAM_LEADER → ASSIGNED_TEAM（SQL 必须带 assignee_team_id = teamId）。
     */
    public DataScopeContext scopeOf(ProjectMember member) {
        if (member == null) {
            // 调用方应先过 requireReadAccess，走到这里的是平台管理员只读
            return DataScopeContext.platformAdminRead();
        }
        if (RoleNames.TEAM_LEADER.equals(member.getRoleCode())) {
            if (member.getTeamId() == null) {
                // 数据异常：班组长没绑班组。给最小可见范围而不是放全量。
                log.warn("班组长未绑定班组，数据范围降级为 NONE: memberId={} userId={} projectId={}",
                        member.getId(), member.getUserId(), member.getProjectId());
                return DataScopeContext.none();
            }
            return new DataScopeContext(DataScope.ASSIGNED_TEAM, member.getTeamId(), RoleNames.TEAM_LEADER);
        }
        return new DataScopeContext(DataScope.PROJECT_ALL, null, member.getRoleCode());
    }

    // ==================== 内部实现 ====================

    private ProjectMember doRequireReadAccess(Long projectId) {
        ProjectMember member = currentMember(projectId);
        if (member != null) {
            return member;
        }
        if (isPlatformAdmin()) {
            log.info("平台管理员只读访问 projectId={} userId={}", projectId, currentUserId());
            return null;
        }
        log.warn("越权拦截(读): userId={} 不是项目 projectId={} 成员，也不是平台管理员", currentUserId(), projectId);
        throw new BizException(ResultCode.NOT_MEMBER);
    }

    private ProjectMember doRequireMember(Long projectId) {
        ProjectMember member = currentMember(projectId);
        if (member == null) {
            if (isPlatformAdmin()) {
                log.warn("越权拦截(写): 平台管理员 userId={} 尝试项目 projectId={} 的写操作（平台管理员不豁免项目写权限）",
                        currentUserId(), projectId);
                throw new BizException(ResultCode.NO_PERMISSION,
                        "平台管理员不能执行项目内业务操作，请由项目成员操作");
            }
            log.warn("越权拦截(写): userId={} 不是项目 projectId={} 的成员", currentUserId(), projectId);
            throw new BizException(ResultCode.NOT_MEMBER);
        }
        return member;
    }

    private ProjectMember checkRole(ProjectMember member, Long projectId, String... allowedRoles) {
        if (allowedRoles == null || allowedRoles.length == 0) {
            return member;
        }
        for (String role : allowedRoles) {
            if (role.equals(member.getRoleCode())) {
                return member;
            }
        }
        log.warn("角色不足: userId={} projectId={} role={} 要求={}",
                currentUserId(), projectId, member.getRoleCode(), String.join("/", allowedRoles));
        throw new BizException(ResultCode.NO_PERMISSION, "当前角色无权执行该操作");
    }

    private ProjectMember currentMember(Long projectId) {
        Long userId = currentUserId();
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        return projectMemberMapper.findMember(userId, projectId);
    }
}
