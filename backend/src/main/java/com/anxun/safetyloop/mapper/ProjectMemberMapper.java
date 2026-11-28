package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.vo.ProjectMemberVO;
import com.anxun.safetyloop.vo.ProjectRoleVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ProjectMemberMapper extends BaseMapper<ProjectMember> {

    /**
     * 查我参与的项目 + 我在该项目的角色。
     * 这是 /api/auth/me 的数据来源，也是前端菜单渲染的依据。
     */
    @Select("""
            SELECT pm.project_id  AS projectId,
                   p.project_name AS projectName,
                   pm.role_code   AS roleCode,
                   pm.team_id     AS teamId
            FROM project_member pm
            JOIN project p ON p.id = pm.project_id
            WHERE pm.user_id = #{userId}
              AND pm.status = 1
              AND pm.deleted = 0
              AND p.deleted = 0
            """)
    List<ProjectRoleVO> listMyProjects(@Param("userId") Long userId);

    /**
     * 项目成员名单（含姓名、岗位、角色）。仅返回在岗（status=1）成员。
     */
    @Select("""
            SELECT pm.user_id    AS userId,
                   u.real_name   AS realName,
                   u.job_title   AS jobTitle,
                   u.phone       AS phone,
                   pm.role_code  AS roleCode,
                   pm.team_id    AS teamId,
                   pm.joined_at  AS joinedAt
            FROM project_member pm
            JOIN sys_user u ON u.id = pm.user_id
            WHERE pm.project_id = #{projectId}
              AND pm.status = 1
              AND pm.deleted = 0
              AND u.deleted = 0
            ORDER BY pm.id
            """)
    List<ProjectMemberVO> listMembers(@Param("projectId") Long projectId);

    /**
     * 查某用户在某项目的成员记录，不存在则返 null。
     * 所有需要"项目内操作"的接口都先调它做越权校验。
     */
    @Select("""
            SELECT * FROM project_member
            WHERE user_id = #{userId}
              AND project_id = #{projectId}
              AND status = 1
              AND deleted = 0
            LIMIT 1
            """)
    ProjectMember findMember(@Param("userId") Long userId, @Param("projectId") Long projectId);
}
