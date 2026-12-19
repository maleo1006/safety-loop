package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.service.HazardService;
import com.anxun.safetyloop.service.ProjectService;
import com.anxun.safetyloop.vo.ProjectDashboardVO;
import com.anxun.safetyloop.vo.ProjectMemberVO;
import com.anxun.safetyloop.vo.ProjectRoleVO;
import com.anxun.safetyloop.vo.ProjectVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 项目模块（读 + 项目工作台入口）。
 * 项目主数据的创建/编辑/成员分配在 AdminProjectController（/api/admin/projects/**）。
 * 所有 /projects/{id}/... 接口先经 ProjectPermissionService：404（不存在）→ 403（无权限）→ 数据范围。
 */
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final HazardService hazardService;

    /**
     * 路径按《04-接口契约》2.2 定为 /mine。
     * 平台管理员返回全平台项目台账（roleCode=null），普通用户返回自己参与的项目。
     */
    @GetMapping("/mine")
    public Result<List<ProjectRoleVO>> listMine() {
        return Result.ok(projectService.listMine());
    }

    @GetMapping("/{projectId}")
    public Result<ProjectVO> detail(@PathVariable Long projectId) {
        return Result.ok(projectService.detail(projectId));
    }

    @GetMapping("/{projectId}/members")
    public Result<List<ProjectMemberVO>> members(@PathVariable Long projectId) {
        return Result.ok(projectService.members(projectId));
    }

    /** 项目工作台：统计随数据范围（班组长=本班组） */
    @GetMapping("/{projectId}/dashboard")
    public Result<ProjectDashboardVO> dashboard(@PathVariable Long projectId) {
        return Result.ok(hazardService.dashboard(projectId));
    }
}
