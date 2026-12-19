package com.anxun.safetyloop.vo;

import com.anxun.safetyloop.entity.Project;
import lombok.Data;

/**
 * 创建项目的返回。
 *
 * 为什么不直接返回 ProjectVO：
 * 创建这一刻，调用者（平台管理员）还不是这个项目的成员，他没有"项目内角色"。
 * 如果硬塞一个角色进去，前端就会误以为自己是项目经理 —— 而项目经理其实是 managerUserId 那个人。
 * 所以创建只回"这个项目建成了"的基本信息，想知道"我在里面是什么角色"，去调 GET /api/projects/{id}。
 */
@Data
public class ProjectCreateVO {

    private Long id;

    private String projectCode;

    private String projectName;

    private Integer status;

    private String statusName;

    public static ProjectCreateVO of(Project project) {
        ProjectCreateVO vo = new ProjectCreateVO();
        vo.setId(project.getId());
        vo.setProjectCode(project.getProjectCode());
        vo.setProjectName(project.getProjectName());
        vo.setStatus(project.getStatus());
        vo.setStatusName(ProjectVO.statusName(project.getStatus()));
        return vo;
    }
}
