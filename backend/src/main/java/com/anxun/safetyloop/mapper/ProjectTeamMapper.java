package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.entity.ProjectTeam;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ProjectTeamMapper extends BaseMapper<ProjectTeam> {

    /**
     * 项目班组列表（带负责人姓名）。
     * ⚠️ project_team 有逻辑删除，@Select 手写 SQL 必须自己带 deleted = 0。
     */
    @Select("""
            SELECT t.id          AS id,
                   t.project_id  AS projectId,
                   t.team_name   AS teamName,
                   t.leader_user_id AS leaderUserId,
                   u.real_name   AS leaderName,
                   t.phone       AS phone
            FROM project_team t
            LEFT JOIN sys_user u ON u.id = t.leader_user_id
            WHERE t.project_id = #{projectId}
              AND t.deleted = 0
            ORDER BY t.id
            """)
    List<com.anxun.safetyloop.vo.ProjectTeamVO> listTeams(@Param("projectId") Long projectId);
}
