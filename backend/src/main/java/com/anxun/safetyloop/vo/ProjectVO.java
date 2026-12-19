package com.anxun.safetyloop.vo;

import com.anxun.safetyloop.common.RoleNames;
import com.anxun.safetyloop.entity.Project;
import com.anxun.safetyloop.entity.ProjectMember;
import lombok.Data;

import java.time.LocalDate;

/**
 * 项目详情。
 *
 * 这里同时装了三种完全不同的"身份"，最容易混，所以每个字段都写清楚它是什么：
 *
 *   managerUserId  —— 这个项目的项目经理是谁（项目表的一个字段，是"别人"）
 *   myRoleCode     —— 我在这个项目里的角色（project_member 里"我"那一行）
 *   platformAdmin  —— 我是不是平台管理员（sys_user 的全局标记，和项目无关）
 *
 * 注意：myRole* 只是给前端显示、控制按钮用的，真正的权限判断永远在后端 ProjectPermissionService。
 */
@Data
public class ProjectVO {

    private Long id;

    private String projectCode;

    private String projectName;

    private String address;

    private String constructionUnit;

    /** 项目经理（别人）。不是"我"的身份，别和 myRoleCode 混。 */
    private Long managerUserId;

    /** 项目经理姓名（列表联表翻译用；detail 场景由 of() 时为 null，前端可忽略） */
    private String managerName;

    private LocalDate startDate;

    private LocalDate endDate;

    private Integer status;

    private String statusName;

    /** 我在这个项目里的角色。平台管理员跨项目查看、或刚创建还没入组时为 null。 */
    private String myRoleCode;

    private String myRoleName;

    private Long myTeamId;

    /** 我是否平台管理员：可跨项目只读，但不能代替项目角色做写操作。 */
    private Boolean platformAdmin;

    /**
     * 详情/列表用：项目本身 + 我在该项目的成员记录 + 我是不是平台管理员。
     *
     * @param member 我在该项目的成员记录；平台管理员跨项目查看时传 null（表示"能看，但不是成员"）
     */
    public static ProjectVO of(Project project, ProjectMember member, boolean platformAdmin) {
        ProjectVO vo = new ProjectVO();
        vo.setId(project.getId());
        vo.setProjectCode(project.getProjectCode());
        vo.setProjectName(project.getProjectName());
        vo.setAddress(project.getAddress());
        vo.setConstructionUnit(project.getConstructionUnit());
        vo.setManagerUserId(project.getManagerUserId());
        vo.setStartDate(project.getStartDate());
        vo.setEndDate(project.getEndDate());
        vo.setStatus(project.getStatus());
        vo.setStatusName(statusName(project.getStatus()));
        vo.setPlatformAdmin(platformAdmin);


        if (member != null) {
            vo.setMyRoleCode(member.getRoleCode());
            vo.setMyRoleName(RoleNames.of(member.getRoleCode()));
            vo.setMyTeamId(member.getTeamId());
        }
        return vo;
    }

    /** 状态码 → 中文。全项目只此一处，前端不硬编码。 */
    public static String statusName(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 1 -> "在建";
            case 2 -> "停工";
            case 3 -> "竣工";
            default -> "未知";
        };
    }
}
