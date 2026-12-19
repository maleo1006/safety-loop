package com.anxun.safetyloop.permission;

/**
 * 一次权限判定的"数据范围"结果：范围 + 班组长场景下的班组 ID + 项目角色。
 *
 * 三个字段一起返回，调用方不用再查一遍成员表。
 */
public record DataScopeContext(DataScope scope, Long teamId, String roleCode) {

    public static DataScopeContext none() {
        return new DataScopeContext(DataScope.NONE, null, null);
    }

    /** 平台管理员的只读监督视图：能看全项目数据，但没有项目内角色。 */
    public static DataScopeContext platformAdminRead() {
        return new DataScopeContext(DataScope.PROJECT_ALL, null, null);
    }

    public boolean teamRestricted() {
        return scope == DataScope.ASSIGNED_TEAM;
    }

    public boolean canSeeAll() {
        return scope == DataScope.PROJECT_ALL;
    }
}
