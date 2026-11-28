package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.service.ProjectService;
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
 * 项目模块（W2 第一批，只读）。
 * 所有 /projects/{id}/... 接口都经过 ProjectAuthHelper 校验，越权统一 20003。
 */
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    /**
     * 路径按《04-接口契约》2.2 定为 /mine。
     * 不用裸 GET /api/projects，是为了和"创建项目 POST /api/projects"区分语义，
     * 也避免以后加"全平台项目列表（管理员）"时打架。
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
}
