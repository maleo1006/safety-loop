package com.anxun.safetyloop.service.impl;

import com.anxun.safetyloop.common.BizException;
import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.common.ResultCode;
import com.anxun.safetyloop.common.RoleNames;
import com.anxun.safetyloop.dto.AdminProjectQuery;
import com.anxun.safetyloop.dto.ProjectCreateRequest;
import com.anxun.safetyloop.dto.ProjectUpdateRequest;
import com.anxun.safetyloop.entity.Project;
import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.entity.SysUser;
import com.anxun.safetyloop.mapper.ProjectMapper;
import com.anxun.safetyloop.mapper.ProjectMemberMapper;
import com.anxun.safetyloop.mapper.SysUserMapper;
import com.anxun.safetyloop.permission.ProjectPermissionService;
import com.anxun.safetyloop.service.AuditService;
import com.anxun.safetyloop.service.MemberService;
import com.anxun.safetyloop.service.ProjectService;
import com.anxun.safetyloop.service.SysUserService;
import com.anxun.safetyloop.vo.ProjectCreateVO;
import com.anxun.safetyloop.vo.ProjectMemberVO;
import com.anxun.safetyloop.vo.ProjectRoleVO;
import com.anxun.safetyloop.vo.ProjectVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final ProjectPermissionService permission;
    private final MemberService memberService;
    private final AuditService auditService;
    private final SysUserMapper userMapper;

    @Override
    public List<ProjectRoleVO> listMine() {
        // 平台管理员没有"我参与的项目"概念，看的是全平台台账（只读）
        if (permission.isPlatformAdmin()) {
            List<ProjectRoleVO> all = projectMapper.listAllForPlatformAdmin();
            all.forEach(p -> p.setRoleName(RoleNames.PLATFORM_ADMIN_LABEL));
            return all;
        }
        Long userId = permission.currentUserId();
        List<ProjectRoleVO> list = projectMemberMapper.listMyProjects(userId);
        list.forEach(p -> p.setRoleName(RoleNames.of(p.getRoleCode())));
        return list;
    }

    @Override
    public ProjectVO detail(Long projectId) {
        Project project = permission.requireProject(projectId);       // 404 优先（P1-5）
        ProjectMember member = permission.requireReadAccess(project); // 403
        ProjectVO vo = ProjectVO.of(project, member, permission.isPlatformAdmin());
        //查询项目经理姓名
        if (project.getManagerUserId() != null) {
            SysUser manager = userMapper.selectById(
                    project.getManagerUserId()
            );
            if (manager != null) {
                vo.setManagerName(manager.getRealName());
            }
        }
        return vo;
    }

    @Override
    public List<ProjectMemberVO> members(Long projectId) {
        Project project = permission.requireProject(projectId);
        permission.requireReadAccess(project);
        List<ProjectMemberVO> list = projectMemberMapper.listMembers(projectId);
        list.forEach(m -> m.setRoleName(RoleNames.of(m.getRoleCode())));
        return list;
    }

    @Override
    public PageResult<ProjectVO> page(AdminProjectQuery query) {
        permission.requirePlatformAdmin();
        Page<ProjectVO> page = new Page<>(query.pageNumOrDefault(), query.pageSizeOrDefault());
        Page<ProjectVO> result = projectMapper.selectProjectPage(page, query);
        // statusName 由后端翻译（VO 的规矩：展示字段不劳烦前端算）
        result.getRecords().forEach(p -> p.setStatusName(ProjectVO.statusName(p.getStatus())));
        return PageResult.of(result);
    }

    /**
     * 创建项目（仅平台管理员）。
     * 顺序：权限 → 唯一性 → 落库 → 项目经理入组 → 出参。
     * 项目经理入组交给 MemberService.assignManager：成员镜像行 + project.manager_user_id 一处维护。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProjectCreateVO create(ProjectCreateRequest req) {
        permission.requirePlatformAdmin();

        // projectCode 是隐患单号前缀，重复了台账就串了
        if (projectMapper.existsByCode(req.getProjectCode()) > 0) {
            throw new BizException(ResultCode.PROJECT_CODE_DUPLICATED);
        }

        // managerUserId 先不落库，由 assignManager 统一写入（否则它看到"已是经理"会跳过入组）
        Project project = new Project();
        project.setProjectCode(req.getProjectCode());
        project.setProjectName(req.getProjectName());
        project.setAddress(req.getAddress());
        project.setConstructionUnit(req.getConstructionUnit());
        project.setStartDate(req.getStartDate());
        project.setEndDate(req.getEndDate());
        project.setStatus(1);
        projectMapper.insert(project);

        memberService.assignManager(project.getId(), req.getManagerUserId());

        auditService.record(project.getId(), "PROJECT", "PROJECT_CREATE", project.getId(),
                Map.of("projectCode", req.getProjectCode(), "managerUserId", req.getManagerUserId()));
        log.info("创建项目 projectId={} projectCode={} managerUserId={} operator={}",
                project.getId(), project.getProjectCode(), req.getManagerUserId(), permission.currentUserId());
        return ProjectCreateVO.of(project);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProjectVO update(Long projectId, ProjectUpdateRequest req) {
        // v1.2：项目主数据维护收归平台管理员（前端方案 §3.1：项目经理聚焦业务，不管组织）
        permission.requirePlatformAdmin();
        Project project = permission.requireProject(projectId);

        if (req.getProjectName() != null) {
            project.setProjectName(req.getProjectName());
        }
        if (req.getAddress() != null) {
            project.setAddress(req.getAddress());
        }
        if (req.getConstructionUnit() != null) {
            project.setConstructionUnit(req.getConstructionUnit());
        }
        if (req.getStartDate() != null) {
            project.setStartDate(req.getStartDate());
        }
        if (req.getEndDate() != null) {
            project.setEndDate(req.getEndDate());
        }
        if (req.getStatus() != null) {
            project.setStatus(req.getStatus());
        }
        projectMapper.updateById(project);

        // 更换项目经理：老经理离场、新经理入组、project.manager_user_id 同步
        if (req.getManagerUserId() != null && !req.getManagerUserId().equals(project.getManagerUserId())) {
            memberService.assignManager(projectId, req.getManagerUserId());
            project.setManagerUserId(req.getManagerUserId());
        }

        auditService.record(projectId, "PROJECT", "PROJECT_UPDATE", projectId, Map.of(
                "status", project.getStatus(), "managerUserId", project.getManagerUserId()));

        ProjectMember member = projectMemberMapper.findMember(permission.currentUserId(), projectId);
        return ProjectVO.of(project, member, true);
    }
}
