package com.anxun.safetyloop.common;

import java.util.Map;
import java.util.Set;

/**
 * 角色定义。这里有一个必须记住的边界：
 *
 *   平台管理员（sys_user.platform_admin = 1）**不是**项目角色，不在这套枚举里。
 *   它是账号上的一个全局标记，决定"能不能建项目、能不能跨项目只读"。
 *
 *   项目角色只有 4 个，存在 project_member.role_code：
 *     MANAGER      项目经理 —— 项目班子一把手，管人、管班组、派发、复查、作废
 *     SAFETY       安全员   —— 巡检上报、派发、复查、催办
 *     TEAM_LEADER  班组长   —— 只接本班组整改，提交整改
 *     SUPERVISOR   监理     —— 上报、复查，不管人、不派活
 *
 * 历史包袱说明：v0.1 曾有一个 role_code='ADMIN' 的"系统管理员"角色，
 * 它和 platform_admin 表达的是同一件事，属于重复定义，已删除。
 * 以后不要再往项目角色里加"管理员"——管理员只有一个含义：平台管理员。
 */
public final class RoleNames {

    public static final String MANAGER = "MANAGER";
    public static final String SAFETY = "SAFETY";
    public static final String TEAM_LEADER = "TEAM_LEADER";
    public static final String SUPERVISOR = "SUPERVISOR";

    /** 平台管理员对外的展示名。它不是 roleCode，别写进 project_member。 */
    public static final String PLATFORM_ADMIN_LABEL = "平台管理员";

    private static final Map<String, String> NAMES = Map.of(
            MANAGER, "项目经理",
            SAFETY, "安全员",
            TEAM_LEADER, "班组负责人",
            SUPERVISOR, "监理"
    );

    private static final Set<String> VALID = NAMES.keySet();

    private RoleNames() {
    }

    public static String of(String roleCode) {
        return roleCode == null ? "" : NAMES.getOrDefault(roleCode, roleCode);
    }

    /** 成员增改角色时先过这一道，避免把 ADMIN 之类已废弃的码写进库 */
    public static boolean isValid(String roleCode) {
        return roleCode != null && VALID.contains(roleCode);
    }
}
