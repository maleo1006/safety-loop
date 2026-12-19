package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.entity.ProjectMember;
import com.anxun.safetyloop.vo.ProjectMemberVO;
import com.anxun.safetyloop.vo.ProjectRoleVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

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

    /**
     * 含离场（status=0）与历史逻辑删除行的查找——"重新加入"用（P1-4）。
     * 判断顺序：先看有没有在岗记录 → 再看离场/历史记录可激活 → 都没有才真正新建。
     */
    @Select("""
            SELECT * FROM project_member
            WHERE user_id = #{userId}
              AND project_id = #{projectId}
            ORDER BY status DESC, deleted ASC, id DESC
            LIMIT 1
            """)
    ProjectMember findAnyMember(@Param("userId") Long userId, @Param("projectId") Long projectId);

    /**
     * 激活（重新加入）：绕过 @TableLogic 的更新限制手写 SQL，
     * 把离场/历史删除行复活并覆盖角色、班组、入场时间。
     */
    @Update("""
            UPDATE project_member
            SET deleted = 0, status = 1, role_code = #{roleCode}, team_id = #{teamId},
                joined_at = NOW()
            WHERE project_id = #{projectId} AND user_id = #{userId}
            """)
    int reactivate(@Param("projectId") Long projectId, @Param("userId") Long userId,
                   @Param("roleCode") String roleCode, @Param("teamId") Long teamId);

    /** 离场（P1-4：不用逻辑删除，保留历史可追溯，且不挡 uk_project_user 唯一约束） */
    @Update("""
            UPDATE project_member
            SET status = 0
            WHERE project_id = #{projectId} AND user_id = #{userId} AND status = 1 AND deleted = 0
            """)
    int deactivate(@Param("projectId") Long projectId, @Param("userId") Long userId);

    /** 该班组下在岗的班组长成员数（删班组守卫 + 一致性校验用） */
    @Select("""
            SELECT COUNT(*) FROM project_member
            WHERE project_id = #{projectId} AND team_id = #{teamId}
              AND status = 1 AND deleted = 0
            """)
    int countMembersInTeam(@Param("projectId") Long projectId, @Param("teamId") Long teamId);
}
