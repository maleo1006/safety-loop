package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.dto.AdminProjectQuery;
import com.anxun.safetyloop.dto.ProjectCreateRequest;
import com.anxun.safetyloop.dto.ProjectUpdateRequest;
import com.anxun.safetyloop.service.ProjectService;
import com.anxun.safetyloop.vo.ProjectCreateVO;
import com.anxun.safetyloop.vo.ProjectVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台管理端·项目管理（v1.2 权限模型：项目主数据维护归平台管理员，接口即权限边界）。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/projects")
@RequiredArgsConstructor
public class AdminProjectController {

    private final ProjectService projectService;

    @GetMapping
    public Result<PageResult<ProjectVO>> page(@Valid AdminProjectQuery query) {
        return Result.ok(projectService.page(query));
    }

    @PostMapping
    public Result<ProjectCreateVO> create(@Valid @RequestBody ProjectCreateRequest req) {
        return Result.ok(projectService.create(req));
    }

    /**
     * 项目详情
     * @param projectId
     * @return
     */
    @GetMapping("/{projectId}")
    public Result<ProjectVO> detail(@PathVariable Long projectId) {
        return Result.ok(projectService.detail(projectId));
    }

    /**
     * 更新项目主数据（名称/地址/参建单位/工期/状态/更换项目经理）。
     * projectCode 不可改（隐患单号前缀）；换项目经理 = 老经理离场 + 新经理入组，事务内完成。
     */
    @PutMapping("/{projectId}")
    public Result<ProjectVO> update(@PathVariable Long projectId,
                                    @Valid @RequestBody ProjectUpdateRequest req) {
        return Result.ok(projectService.update(projectId, req));
    }
}
