package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.dto.AdminProjectQuery;
import com.anxun.safetyloop.entity.Project;
import com.anxun.safetyloop.vo.ProjectRoleVO;
import com.anxun.safetyloop.vo.ProjectVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ProjectMapper extends BaseMapper<Project> {

    /**
     * 项目编号是否已被占用。
     * ⚠️ deleted = 0 必须手写：@TableLogic 只管 MyBatis-Plus 自动生成的 SQL，管不到 @Select。
     */
    @Select("SELECT COUNT(*) FROM project WHERE project_code = #{projectCode} AND deleted = 0")
    int existsByCode(@Param("projectCode") String projectCode);

    /**
     * 平台管理员的"我的项目"视图：全部项目，只读。
     *
     * roleCode 故意返回 NULL：平台管理员在任何项目里都没有项目角色，
     * 硬塞一个假角色会让前端按钮显隐判断失真。roleName 由 Service 补成"平台管理员"用于展示。
     */
    @Select("""
            SELECT p.id          AS projectId,
                   p.project_name AS projectName,
                   NULL           AS roleCode,
                   NULL           AS teamId
            FROM project p
            WHERE p.deleted = 0
            ORDER BY p.id
            """)
    List<ProjectRoleVO> listAllForPlatformAdmin();

    /** 平台管理员项目分页列表（带项目经理姓名） */
    @Select("""
            <script>
            SELECT p.id                 AS id,
                   p.project_code       AS projectCode,
                   p.project_name       AS projectName,
                   p.address            AS address,
                   p.construction_unit  AS constructionUnit,
                   p.manager_user_id    AS managerUserId,
                   u.real_name          AS managerName,
                   p.start_date         AS startDate,
                   p.end_date           AS endDate,
                   p.status             AS status,
                   p.created_at         AS createdAt
            FROM project p
            LEFT JOIN sys_user u ON u.id = p.manager_user_id
            WHERE p.deleted = 0
            <if test='q.keyword != null and q.keyword != ""'>
                AND (p.project_code LIKE CONCAT('%', #{q.keyword}, '%')
                  OR p.project_name LIKE CONCAT('%', #{q.keyword}, '%'))
            </if>
            <if test='q.status != null'> AND p.status = #{q.status} </if>
            ORDER BY p.id DESC
            </script>
            """)
    Page<ProjectVO> selectProjectPage(Page<ProjectVO> page, @Param("q") AdminProjectQuery q);

    /** 平台总览：项目状态分布 */
    @Select("""
            SELECT status, COUNT(*) AS cnt FROM project WHERE deleted = 0 GROUP BY status
            """)
    List<StatusRow> countByStatus();

    @lombok.Data
    class StatusRow {
        private Integer status;
        private long cnt;
    }
}
