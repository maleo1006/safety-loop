package com.anxun.safetyloop.vo;

import lombok.Data;

import java.util.List;

/**
 * GET /api/auth/me 的返回，结构与《04-接口契约》3.2 一致：
 * { user: {...}, projects: [...] }
 * 前端登录后靠它决定菜单；后端每次仍按 token 重算权限，不信前端传来的角色。
 */
@Data
public class MeVO {

    private UserBriefVO user;

    /** 我是否平台管理员（全局身份）。前端据此进入 /admin 工作区 */
    private Boolean platformAdmin;

    private List<ProjectRoleVO> projects;
}
