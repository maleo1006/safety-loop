package com.anxun.safetyloop.service;

import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.dto.AdminProjectQuery;
import com.anxun.safetyloop.dto.ProjectCreateRequest;
import com.anxun.safetyloop.dto.ProjectUpdateRequest;
import com.anxun.safetyloop.vo.ProjectCreateVO;
import com.anxun.safetyloop.vo.ProjectMemberVO;
import com.anxun.safetyloop.vo.ProjectRoleVO;
import com.anxun.safetyloop.vo.ProjectVO;

import java.util.List;

/**
 * 项目模块。v1.2 权限模型：
 *   读（列表/详情/成员）：项目成员 或 平台管理员；
 *   项目主数据维护（建/改/换项目经理）：平台管理员（前端方案 v1.1 §3.1）；
 *   项目内业务（班组、隐患）：项目角色，见 TeamService / HazardService。
 */
public interface ProjectService {

    /** 我参与的项目列表（平台管理员返回全平台项目台账，roleCode=null） */
    List<ProjectRoleVO> listMine();

    ProjectVO detail(Long projectId);

    List<ProjectMemberVO> members(Long projectId);

    /** 平台管理员的项目分页列表（管理页） */
    PageResult<ProjectVO> page(AdminProjectQuery query);

    /** 创建项目（仅平台管理员；项目经理自动入组） */
    ProjectCreateVO create(ProjectCreateRequest req);

    /** 更新项目主数据（仅平台管理员；更换项目经理走 MemberService.assignManager） */
    ProjectVO update(Long projectId, ProjectUpdateRequest req);
}
