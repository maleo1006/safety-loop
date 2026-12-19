package com.anxun.safetyloop.vo;

import com.anxun.safetyloop.entity.ProjectTeam;
import com.anxun.safetyloop.entity.SysUser;
import lombok.Data;

/**
 * 班组列表项。leaderName 是联表/补查出来的展示字段，不属于 project_team 表。
 */
@Data
public class ProjectTeamVO {

    private Long id;

    private Long projectId;

    private String teamName;

    private Long leaderUserId;

    private String leaderName;

    private String phone;

    public static ProjectTeamVO of(ProjectTeam team, SysUser leader) {
        ProjectTeamVO vo = new ProjectTeamVO();
        vo.setId(team.getId());
        vo.setProjectId(team.getProjectId());
        vo.setTeamName(team.getTeamName());
        vo.setLeaderUserId(team.getLeaderUserId());
        vo.setPhone(team.getPhone());
        vo.setLeaderName(leader == null ? "" : leader.getRealName());
        return vo;
    }
}
