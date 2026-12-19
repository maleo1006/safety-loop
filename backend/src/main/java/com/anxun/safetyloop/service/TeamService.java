package com.anxun.safetyloop.service;

import com.anxun.safetyloop.dto.TeamRequest;
import com.anxun.safetyloop.vo.ProjectTeamVO;

import java.util.List;

/**
 * 班组管理（项目经理负责班组业务信息：名称/电话/负责人；成员关系归平台管理员）。
 * 班组与成员的一致性规则：project_team.leader_user_id 与 project_member.team_id 双向同步，
 * 一个班组长只属于一个班组（P1-3）。
 */
public interface TeamService {

    List<ProjectTeamVO> list(Long projectId);

    ProjectTeamVO create(Long projectId, TeamRequest req);

    ProjectTeamVO update(Long projectId, Long teamId, TeamRequest req);

    void delete(Long projectId, Long teamId);
}
