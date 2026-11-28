package com.anxun.safetyloop.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 项目详情 / 列表项。带上 myRoleCode —— 前端据此显示"你在本项目是安全员"，并据此决定哪些按钮可点。
 * 注意这只是展示用，真正的权限判断永远在后端。
 */
@Data
public class ProjectVO {

    private Long id;

    private String projectCode;

    private String projectName;

    private String address;

    private String constructionUnit;

    private Long managerUserId;

    private LocalDate startDate;

    private LocalDate endDate;

    private Integer status;

    private String statusName;

    private String myRoleCode;

    private String myRoleName;

    private Long myTeamId;

    /** 当前用户是否平台管理员（可跨项目只读，但不能代替项目角色做业务动作） */
    private Boolean platformAdmin;
}
