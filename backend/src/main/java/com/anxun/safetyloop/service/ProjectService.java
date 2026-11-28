package com.anxun.safetyloop.service;

import com.anxun.safetyloop.vo.ProjectMemberVO;
import com.anxun.safetyloop.vo.ProjectRoleVO;
import com.anxun.safetyloop.vo.ProjectVO;

import java.util.List;

/**
 * 项目服务接口。
 * 实现见 {@link com.anxun.safetyloop.service.impl.ProjectServiceImpl}。
 */
public interface ProjectService {

    /**
     * 我参与的项目列表。数据来自 project_member，天然带"我在该项目的角色"。
     */
    List<ProjectRoleVO> listMine();

    /**
     * 项目详情。读操作走 requireReadAccess：成员可见，平台管理员也可跨项目查看（myRole 为空）。
     */
    ProjectVO detail(Long projectId);

    /**
     * 项目成员名单。成员或平台管理员可见——数据最小暴露原则：外人连有几个人都不该知道。
     */
    List<ProjectMemberVO> members(Long projectId);
}
