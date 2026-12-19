package com.anxun.safetyloop.service.impl;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.common.RoleNames;
import com.anxun.safetyloop.dto.TeamRequest;
import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.entity.ProjectTeam;
import com.anxun.safetyloop.entity.SysUser;
import com.anxun.safetyloop.mapper.HazardMapper;
import com.anxun.safetyloop.mapper.ProjectMemberMapper;
import com.anxun.safetyloop.mapper.ProjectTeamMapper;
import com.anxun.safetyloop.mapper.SysUserMapper;
import com.anxun.safetyloop.permission.ProjectPermissionService;
import com.anxun.safetyloop.service.AuditService;
import com.anxun.safetyloop.service.TeamService;
import com.anxun.safetyloop.vo.ProjectTeamVO;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {

    private final ProjectPermissionService permission;
    private final ProjectTeamMapper projectTeamMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final SysUserMapper sysUserMapper;
    private final HazardMapper hazardMapper;
    private final AuditService auditService;

    @Override
    public List<ProjectTeamVO> list(Long projectId) {
        permission.requireProject(projectId);
        permission.requireReadAccess(projectId);
        return projectTeamMapper.listTeams(projectId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProjectTeamVO create(Long projectId, TeamRequest req) {
        permission.requireProject(projectId);
        permission.requireRole(projectId, RoleNames.MANAGER);

        ProjectTeam team = new ProjectTeam();
        team.setProjectId(projectId);
        team.setTeamName(req.getTeamName());
        team.setPhone(req.getPhone());
        team.setLeaderUserId(req.getLeaderUserId());
        projectTeamMapper.insert(team);

        if (req.getLeaderUserId() != null) {
            bindLeader(projectId, team.getId(), req.getLeaderUserId());
        }

        auditService.record(projectId, "TEAM", "TEAM_CREATE", team.getId(),
                Map.of("teamName", req.getTeamName(), "leaderUserId", s(req.getLeaderUserId())));
        return toVO(team);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProjectTeamVO update(Long projectId, Long teamId, TeamRequest req) {
        permission.requireProject(projectId);
        permission.requireRole(projectId, RoleNames.MANAGER);

        ProjectTeam team = requireTeamInProject(projectId, teamId);
        Long oldLeaderId = team.getLeaderUserId();

        ProjectTeam update = new ProjectTeam();
        update.setId(teamId);
        if (req.getTeamName() != null) {
            update.setTeamName(req.getTeamName());
        }
        if (req.getPhone() != null) {
            update.setPhone(req.getPhone());
        }
        if (req.getLeaderUserId() != null && !req.getLeaderUserId().equals(oldLeaderId)) {
            update.setLeaderUserId(req.getLeaderUserId());
        }
        projectTeamMapper.updateById(update);

        if (req.getLeaderUserId() != null && !req.getLeaderUserId().equals(oldLeaderId)) {
            // 老负责人解绑，新负责人绑定（换人 = 一个人只带一个班组，P1-3）
            if (oldLeaderId != null) {
                unbindLeader(projectId, oldLeaderId, teamId);
            }
            bindLeader(projectId, teamId, req.getLeaderUserId());
        }

        auditService.record(projectId, "TEAM", "TEAM_UPDATE", teamId,
                Map.of("teamName", s(req.getTeamName()),
                        "leaderFrom", s(oldLeaderId), "leaderTo", s(req.getLeaderUserId())));
        ProjectTeam fresh = projectTeamMapper.selectById(teamId);
        return toVO(fresh);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long projectId, Long teamId) {
        permission.requireProject(projectId);
        permission.requireRole(projectId, RoleNames.MANAGER);

        requireTeamInProject(projectId, teamId);

        // 守卫一：未闭环隐患挂着（docs/04 §3.14）
        if (hazardMapper.countOpenByTeam(teamId) > 0) {
            throw new BizException(ResultCode.TEAM_HAS_OPEN_HAZARD);
        }
        // 守卫二：还有班组成员归属在此班组
        if (projectMemberMapper.countMembersInTeam(projectId, teamId) > 0) {
            throw new BizException(ResultCode.TEAM_HAS_MEMBER);
        }

        projectTeamMapper.deleteById(teamId); // @TableLogic → 逻辑删除

        auditService.record(projectId, "TEAM", "TEAM_DELETE", teamId, null);
        log.info("班组删除 projectId={} teamId={} operator={}", projectId, teamId, permission.currentUserId());
    }

    private ProjectTeam requireTeamInProject(Long projectId, Long teamId) {
        ProjectTeam team = projectTeamMapper.selectById(teamId);
        if (team == null || !projectId.equals(team.getProjectId())) {
            throw new BizException(ResultCode.TEAM_NOT_FOUND);
        }
        return team;
    }

    /** 绑定班组长：必须是本项目在岗的 TEAM_LEADER 成员；成员归属指向本班组；旧班组关系解绑 */
    private void bindLeader(Long projectId, Long teamId, Long leaderUserId) {
        ProjectMember member = projectMemberMapper.findMember(leaderUserId, projectId);
        if (member == null || !RoleNames.TEAM_LEADER.equals(member.getRoleCode())) {
            throw new BizException(ResultCode.PARAM_ERROR, "班组负责人必须是本项目在岗的班组长成员");
        }
        // 他原来带别的班组 → 解绑旧班组
        if (member.getTeamId() != null && !member.getTeamId().equals(teamId)) {
            LambdaUpdateWrapper<ProjectTeam> oldTeam = new LambdaUpdateWrapper<>();
            oldTeam.eq(ProjectTeam::getId, member.getTeamId())
                    .eq(ProjectTeam::getLeaderUserId, leaderUserId)
                    .set(ProjectTeam::getLeaderUserId, null);
            projectTeamMapper.update(null, oldTeam);
        }
        LambdaUpdateWrapper<ProjectMember> memberUpdate = new LambdaUpdateWrapper<>();
        memberUpdate.eq(ProjectMember::getId, member.getId())
                .set(ProjectMember::getTeamId, teamId);
        projectMemberMapper.update(null, memberUpdate);
    }

    private void unbindLeader(Long projectId, Long oldLeaderId, Long teamId) {
        LambdaUpdateWrapper<ProjectMember> memberUpdate = new LambdaUpdateWrapper<>();
        memberUpdate.eq(ProjectMember::getProjectId, projectId)
                .eq(ProjectMember::getUserId, oldLeaderId)
                .eq(ProjectMember::getTeamId, teamId)
                .set(ProjectMember::getTeamId, null);
        projectMemberMapper.update(null, memberUpdate);
    }

    private ProjectTeamVO toVO(ProjectTeam team) {
        SysUser leader = null;
        if (team.getLeaderUserId() != null) {
            leader = sysUserMapper.selectById(team.getLeaderUserId());
        }
        return ProjectTeamVO.of(team, leader);
    }

    private String s(Object v) {
        return v == null ? "" : String.valueOf(v);
    }
}
