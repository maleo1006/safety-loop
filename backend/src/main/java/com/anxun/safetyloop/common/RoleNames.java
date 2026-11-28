package com.anxun.safetyloop.common;

import java.util.Map;

/**
 * 角色码 ↔ 中文名。前后端展示、日志、导出都要用，集中一处避免各模块复制。
 */
public final class RoleNames {

    private static final Map<String, String> NAMES = Map.of(
            "ADMIN", "系统管理员",
            "MANAGER", "项目经理",
            "SAFETY", "安全员",
            "TEAM_LEADER", "班组负责人",
            "SUPERVISOR", "监理"
    );

    private RoleNames() {
    }

    public static String of(String roleCode) {
        return roleCode == null ? "" : NAMES.getOrDefault(roleCode, roleCode);
    }
}
