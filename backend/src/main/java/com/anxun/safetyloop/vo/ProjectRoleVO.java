package com.anxun.safetyloop.vo;

import lombok.Data;

/**
 * 我参与的项目 + 我在该项目中的角色。
 */
@Data
public class ProjectRoleVO {

    private Long projectId;

    private String projectName;

    private String roleCode;

    private String roleName;

    private Long teamId;
}
