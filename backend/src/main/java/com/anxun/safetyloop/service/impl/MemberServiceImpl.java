package com.anxun.safetyloop.service.impl;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.common.RoleNames;
import com.anxun.safetyloop.dto.MemberAddRequest;
import com.anxun.safetyloop.dto.MemberRoleRequest;
import com.anxun.safetyloop.entity.Project;
import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.entity.ProjectTeam;
import com.anxun.safetyloop.entity.SysUser;
import com.anxun.safetyloop.mapper.HazardMapper;
import com.anxun.safetyloop.mapper.ProjectMapper;
import com.anxun.safetyloop.mapper.ProjectMemberMapper;
import com.anxun.safetyloop.mapper.ProjectTeamMapper;
import com.anxun.safetyloop.mapper.SysUserMapper;
import com.anxun.safetyloop.permission.ProjectPermissionService;
import com.anxun.safetyloop.service.AuditService;
import com.anxun.safetyloop.service.MemberService;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private final ProjectPermissionService permission;
    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final ProjectTeamMapper projectTeamMapper;
    private final SysUserMapper sysUserMapper;
    private final HazardMapper hazardMapper;
    private final AuditService auditService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(Long projectId, MemberAddRequest req) {
        permission.requirePlatformAdmin();
        permission.requireProject(projectId);

        SysUser user = sysUserMapper.selectById(req.getUserId());
        if (user == null) {
            throw new BizException(ResultCode.USER_NOT_EXIST);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(ResultCode.USER_DISABLED);
        }
        checkRoleCode(req.getRoleCode());
        ProjectTeam team = validateTeamBinding(projectId, req.getRoleCode(), req.getTeamId(), req.getUserId());

        // P1-4：在岗 → 拒绝；离场/历史删除 → 激活原记录；都没有 → 新建
        if (projectMemberMapper.findMember(req.getUserId(), projectId) != null) {
            throw new BizException(ResultCode.MEMBER_EXISTS);
        }
        ProjectMember anyRow = projectMemberMapper.findAnyMember(req.getUserId(), projectId);
        if (anyRow != null) {
            projectMemberMapper.reactivate(projectId, req.getUserId(), req.getRoleCode(), req.getTeamId());
        } else {
            ProjectMember member = new ProjectMember();
            member.setProjectId(projectId);
            member.setUserId(req.getUserId());
            member.setRoleCode(req.getRoleCode());
            member.setTeamId(req.getTeamId());
            member.setStatus(1);
            projectMemberMapper.insert(member);
        }

        // 班组长入组且班组无负责人 → 自动接上（member.team_id 与 team.leader_user_id 双向一致，P1-3）
        if (team != null && team.getLeaderUserId() == null) {
            ProjectTeam teamUpdate = new ProjectTeam();
            teamUpdate.setId(team.getId());
            teamUpdate.setLeaderUserId(req.getUserId());
            projectTeamMapper.updateById(teamUpdate);
        }

        auditService.record(projectId, "MEMBER", "MEMBER_ADD", req.getUserId(),
                Map.of("roleCode", req.getRoleCode(), "teamId", s(req.getTeamId())));
        log.info("成员加入 projectId={} userId={} role={} operator={}",
                projectId, req.getUserId(), req.getRoleCode(), permission.currentUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeRole(Long projectId, Long userId, MemberRoleRequest req) {
        permission.requirePlatformAdmin();
        permission.requireProject(projectId);

        ProjectMember member = projectMemberMapper.findMember(userId, projectId);
        if (member == null) {
            throw new BizException(ResultCode.NOT_MEMBER, "该用户不是本项目在岗成员");
        }
        checkRoleCode(req.getRoleCode());
        ProjectTeam newTeam = validateTeamBinding(projectId, req.getRoleCode(), req.getTeamId(), userId);

        String oldRole = member.getRoleCode();
        // 角色不再是 TEAM_LEADER，或换班组：先解绑旧班组关系
        if (RoleNames.TEAM_LEADER.equals(oldRole) && member.getTeamId() != null
                && !member.getTeamId().equals(req.getTeamId())) {
            unbindTeamLeader(projectId, userId, member.getTeamId());
        }

        ProjectMember update = new ProjectMember();
        update.setId(member.getId());
        update.setRoleCode(req.getRoleCode());
        update.setTeamId(req.getTeamId());
        projectMemberMapper.updateById(update);

        // 新班组无负责人时接上（换班组/角色变班组长）
        if (newTeam != null && newTeam.getLeaderUserId() == null) {
            ProjectTeam teamUpdate = new ProjectTeam();
            teamUpdate.setId(newTeam.getId());
            teamUpdate.setLeaderUserId(userId);
            projectTeamMapper.updateById(teamUpdate);
        }

        auditService.record(projectId, "MEMBER", "MEMBER_ROLE_CHANGE", userId,
                Map.of("fromRole", s(oldRole), "toRole", req.getRoleCode(), "teamId", s(req.getTeamId())));
        log.info("成员角色变更 projectId={} userId={} {} -> {} operator={}",
                projectId, userId, oldRole, req.getRoleCode(), permission.currentUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long projectId, Long userId) {
        permission.requirePlatformAdmin();
        Project project = permission.requireProject(projectId);

        ProjectMember member = projectMemberMapper.findMember(userId, projectId);
        if (member == null) {
            throw new BizException(ResultCode.NOT_MEMBER, "该用户不是本项目在岗成员");
        }
        if (userId.equals(project.getManagerUserId())) {
            throw new BizException(ResultCode.MEMBER_IS_MANAGER);
        }

        // 班组长离场：班组负责人悬空，等平台管理员重新指派
        if (RoleNames.TEAM_LEADER.equals(member.getRoleCode()) && member.getTeamId() != null) {
            unbindTeamLeader(projectId, userId, member.getTeamId());
        }

        int openHazards = hazardMapper.countOpenByAssignee(userId);
        projectMemberMapper.deactivate(projectId, userId);

        auditService.record(projectId, "MEMBER", "MEMBER_REMOVE", userId,
                Map.of("roleCode", s(member.getRoleCode()), "openHazardsOnLeave", openHazards));
        log.info("成员离场 projectId={} userId={} openHazards={} operator={}",
                projectId, userId, openHazards, permission.currentUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignManager(Long projectId, Long newManagerUserId) {
        permission.requirePlatformAdmin();
        Project project = permission.requireProject(projectId);

        SysUser newManager = sysUserMapper.selectById(newManagerUserId);
        if (newManager == null) {
            throw new BizException(ResultCode.USER_NOT_EXIST);
        }
        if (newManager.getStatus() != null && newManager.getStatus() == 0) {
            throw new BizException(ResultCode.USER_DISABLED, "新项目经理账号已被禁用");
        }

        Long oldManagerId = project.getManagerUserId();
        if (newManagerUserId.equals(oldManagerId)) {
            return;
        }

        // 老经理离场（保留历史，不物理/逻辑删）
        if (oldManagerId != null) {
            projectMemberMapper.deactivate(projectId, oldManagerId);
        }

        // 新经理：有历史记录（离场/在岗）→ 激活为 MANAGER；没有 → 新建镜像行
        ProjectMember anyRow = projectMemberMapper.findAnyMember(newManagerUserId, projectId);
        if (anyRow != null) {
            projectMemberMapper.reactivate(projectId, newManagerUserId, RoleNames.MANAGER, null);
        } else {
            ProjectMember member = new ProjectMember();
            member.setProjectId(projectId);
            member.setUserId(newManagerUserId);
            member.setRoleCode(RoleNames.MANAGER);
            member.setStatus(1);
            projectMemberMapper.insert(member);
        }

        // 唯一事实源：project.manager_user_id
        Project update = new Project();
        update.setId(projectId);
        update.setManagerUserId(newManagerUserId);
        projectMapper.updateById(update);

        Map<String, Object> detail = new HashMap<>();
        detail.put("newManagerUserId", newManagerUserId);
        detail.put("oldManagerUserId", s(oldManagerId));
        auditService.record(projectId, "PROJECT", "PROJECT_MANAGER_CHANGE", projectId, detail);
    }

    private void checkRoleCode(String roleCode) {
        if (!RoleNames.isValid(roleCode)) {
            throw new BizException(ResultCode.PARAM_ERROR,
                    "项目角色只有 4 个：MANAGER / SAFETY / TEAM_LEADER / SUPERVISOR");
        }
        if (RoleNames.MANAGER.equals(roleCode)) {
            throw new BizException(ResultCode.PARAM_ERROR,
                    "项目经理不在成员管理中分配：请通过\"项目信息-更换项目经理\"任命");
        }
    }

    /**
     * TEAM_LEADER 必须绑定本项目班组且班组负责人一致（P1-3）；其他角色 teamId 必须为空。
     *
     * @param targetUserId 被操作的成员（加入的/改角色的）
     */
    private ProjectTeam validateTeamBinding(Long projectId, String roleCode, Long teamId, Long targetUserId) {
        if (!RoleNames.TEAM_LEADER.equals(roleCode)) {
            if (teamId != null) {
                throw new BizException(ResultCode.PARAM_ERROR, "只有班组长需要指定班组，其他角色 teamId 必须为空");
            }
            return null;
        }
        if (teamId == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "班组长必须指定所属班组");
        }
        ProjectTeam team = projectTeamMapper.selectById(teamId);
        if (team == null || !projectId.equals(team.getProjectId())) {
            throw new BizException(ResultCode.TEAM_NOT_IN_PROJECT);
        }
        if (team.getLeaderUserId() != null && !team.getLeaderUserId().equals(targetUserId)) {
            throw new BizException(ResultCode.TEAM_LEADER_OCCUPIED);
        }
        return team;
    }

    /** 解绑班组长与班组：成员归属清空，班组负责人若是本人则悬空 */
    private void unbindTeamLeader(Long projectId, Long userId, Long teamId) {
        LambdaUpdateWrapper<ProjectMember> memberUpdate = new LambdaUpdateWrapper<>();
        memberUpdate.eq(ProjectMember::getProjectId, projectId)
                .eq(ProjectMember::getUserId, userId)
                .set(ProjectMember::getTeamId, null);
        projectMemberMapper.update(null, memberUpdate);

        LambdaUpdateWrapper<ProjectTeam> teamUpdate = new LambdaUpdateWrapper<>();
        teamUpdate.eq(ProjectTeam::getId, teamId)
                .eq(ProjectTeam::getLeaderUserId, userId)
                .set(ProjectTeam::getLeaderUserId, null);
        projectTeamMapper.update(null, teamUpdate);
    }

    private String s(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
