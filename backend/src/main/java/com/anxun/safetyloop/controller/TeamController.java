package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.dto.TeamRequest;
import com.anxun.safetyloop.service.TeamService;
import com.anxun.safetyloop.vo.ProjectTeamVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 班组管理（项目经理负责班组业务信息；成员关系归平台管理员）。
 * 班组负责人与成员归属双向一致：一个班组长只带一个班组。
 */
@RestController
@RequestMapping("/api/projects/{projectId}/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;

    /** 班组列表：项目成员/平台管理员可见（派发隐患时选班组用） */
    @GetMapping
    public Result<List<ProjectTeamVO>> list(@PathVariable Long projectId) {
        return Result.ok(teamService.list(projectId));
    }

    @PostMapping
    public Result<ProjectTeamVO> create(@PathVariable Long projectId, @Valid @RequestBody TeamRequest req) {
        return Result.ok(teamService.create(projectId, req));
    }

    @PutMapping("/{teamId}")
    public Result<ProjectTeamVO> update(@PathVariable Long projectId, @PathVariable Long teamId,
                                        @Valid @RequestBody TeamRequest req) {
        return Result.ok(teamService.update(projectId, teamId, req));
    }

    /** 删除班组：有未闭环隐患或有成员归属时拒绝 */
    @DeleteMapping("/{teamId}")
    public Result<Void> delete(@PathVariable Long projectId, @PathVariable Long teamId) {
        teamService.delete(projectId, teamId);
        return Result.ok();
    }
}
