package com.anxun.safetyloop.service.impl;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.common.RoleNames;
import com.anxun.safetyloop.entity.Project;
import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.mapper.ProjectMapper;
import com.anxun.safetyloop.mapper.ProjectMemberMapper;
import com.anxun.safetyloop.security.ProjectAuthHelper;
import com.anxun.safetyloop.security.UserContext;
import com.anxun.safetyloop.service.ProjectService;
import com.anxun.safetyloop.vo.ProjectMemberVO;
import com.anxun.safetyloop.vo.ProjectRoleVO;
import com.anxun.safetyloop.vo.ProjectVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final ProjectAuthHelper projectAuthHelper;

    @Override
    public List<ProjectRoleVO> listMine() {
        Long userId = UserContext.getUserId();
        List<ProjectRoleVO> list = projectMemberMapper.listMyProjects(userId);
        list.forEach(p -> p.setRoleName(RoleNames.of(p.getRoleCode())));
        return list;
    }

    @Override
    public ProjectVO detail(Long projectId) {
        ProjectMember member = projectAuthHelper.requireReadAccess(projectId);
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BizException(ResultCode.PROJECT_NOT_FOUND);
        }
        return toVO(project, member);
    }

    @Override
    public List<ProjectMemberVO> members(Long projectId) {
        projectAuthHelper.requireReadAccess(projectId);
        List<ProjectMemberVO> list = projectMemberMapper.listMembers(projectId);
        list.forEach(m -> m.setRoleName(RoleNames.of(m.getRoleCode())));
        return list;
    }

    /**
     * Entity → VO。member == null 表示调用者是平台管理员但非本项目成员：
     * 展示上要能区分"我是成员"和"我只是能看"。
     */
    private ProjectVO toVO(Project project, ProjectMember member) {
        ProjectVO vo = new ProjectVO();
        vo.setId(project.getId());
        vo.setProjectCode(project.getProjectCode());
        vo.setProjectName(project.getProjectName());
        vo.setAddress(project.getAddress());
        vo.setConstructionUnit(project.getConstructionUnit());
        vo.setManagerUserId(project.getManagerUserId());
        vo.setStartDate(project.getStartDate());
        vo.setEndDate(project.getEndDate());
        vo.setStatus(project.getStatus());
        vo.setStatusName(statusName(project.getStatus()));
        vo.setPlatformAdmin(projectAuthHelper.isCurrentUserPlatformAdmin());
        if (member != null) {
            vo.setMyRoleCode(member.getRoleCode());
            vo.setMyRoleName(RoleNames.of(member.getRoleCode()));
            vo.setMyTeamId(member.getTeamId());
        }
        return vo;
    }

    private String statusName(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 1 -> "在建";
            case 2 -> "停工";
            case 3 -> "竣工";
            default -> "未知";
        };
    }
}
