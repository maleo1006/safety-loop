package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.dto.MemberAddRequest;
import com.anxun.safetyloop.dto.MemberRoleRequest;
import com.anxun.safetyloop.service.MemberService;
import com.anxun.safetyloop.service.ProjectService;
import com.anxun.safetyloop.vo.ProjectMemberVO;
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
 * 平台管理端·项目成员分配（v1.2 权限模型：**成员关系统一由平台管理员维护**，项目经理不管成员）。
 *
 * 成员生命周期：加入 → 在岗 → 离场（status=0，保留历史）→ 重新加入（激活原记录）。
 * 移出项目经理请先在项目信息中更换项目经理。
 */
@RestController
@RequestMapping("/api/admin/projects/{projectId}/members")
@RequiredArgsConstructor
public class AdminMemberController {

    private final MemberService memberService;
    private final ProjectService projectService;

    /** 成员名单与业务读接口共用（成员/平台管理员可见） */
    @GetMapping
    public Result<List<ProjectMemberVO>> list(@PathVariable Long projectId) {
        return Result.ok(projectService.members(projectId));
    }

    /** 加入成员（曾离场的用户 = 重新加入，激活原记录并覆盖角色/班组） */
    @PostMapping
    public Result<Void> add(@PathVariable Long projectId, @Valid @RequestBody MemberAddRequest req) {
        memberService.add(projectId, req);
        return Result.ok();
    }

    /** 调整成员角色/班组归属（班组长必须绑班组，其他角色必须不绑） */
    @PutMapping("/{userId}")
    public Result<Void> changeRole(@PathVariable Long projectId, @PathVariable Long userId,
                                   @Valid @RequestBody MemberRoleRequest req) {
        memberService.changeRole(projectId, userId, req);
        return Result.ok();
    }

    /** 移出项目（离场，保留历史与审计） */
    @DeleteMapping("/{userId}")
    public Result<Void> remove(@PathVariable Long projectId, @PathVariable Long userId) {
        memberService.remove(projectId, userId);
        return Result.ok();
    }
}
