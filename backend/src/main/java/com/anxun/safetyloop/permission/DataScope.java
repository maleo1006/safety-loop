package com.anxun.safetyloop.permission;

/**
 * 数据范围（P1-2）：用户在当前项目里能看哪些业务数据。
 *
 * 三层权限模型的第三层（前两层：身份 Identity / 项目角色 Project Role）。
 * 同一用户在不同项目可以拥有不同 DataScope，例：
 *   用户 A：项目1 SAFETY → PROJECT_ALL；项目2 TEAM_LEADER → ASSIGNED_TEAM(班组X)。
 *
 * 关键要求：ASSIGNED_TEAM 的过滤必须发生在 SQL 层（WHERE assignee_team_id = ?），
 * 不允许先查全项目再在 Java 内存里过滤。
 */
public enum DataScope {

    /** 项目全部数据（MANAGER / SAFETY / SUPERVISOR；平台管理员的只读监督视图也走这个） */
    PROJECT_ALL,

    /** 仅本班组数据（TEAM_LEADER，附带 teamId 过滤） */
    ASSIGNED_TEAM,

    /** 无项目数据访问权限（非项目成员且非平台管理员） */
    NONE
}
