package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 项目成员：权限体系的核心表。
 * 同一用户在不同项目可以有不同角色，这就是"项目级权限"。
 *
 * 只存 4 个项目角色（MANAGER / SAFETY / TEAM_LEADER / SUPERVISOR）。
 * 平台管理员不在这张表里 —— 它是 sys_user.platform_admin 的全局标记，
 * 跨项目、不担项目内责任，所以不给它项目成员身份。
 */
@Data
@TableName("project_member")
public class ProjectMember {

    public static final String ROLE_MANAGER = "MANAGER";
    public static final String ROLE_SAFETY = "SAFETY";
    public static final String ROLE_TEAM_LEADER = "TEAM_LEADER";
    public static final String ROLE_SUPERVISOR = "SUPERVISOR";

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long projectId;

    private Long userId;

    private String roleCode;

    private Long teamId;

    private Integer status;

    private LocalDateTime joinedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(fill = FieldFill.INSERT)
    private Long createdBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedBy;

    @TableLogic
    private Integer deleted;
}
