package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.dto.AuditQuery;
import com.anxun.safetyloop.vo.AuditLogVO;
import com.anxun.safetyloop.entity.AuditLog;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {

    /**
     * 审计日志分页（带操作人姓名/项目名）。审计只追加不修改，这里只有读。
     */
    @Select("""
            <script>
            SELECT a.id            AS id,
                   a.project_id    AS projectId,
                   p.project_name  AS projectName,
                   a.user_id       AS userId,
                   u.real_name     AS userName,
                   a.module        AS module,
                   a.action        AS action,
                   a.target_id     AS targetId,
                   a.request_uri   AS requestUri,
                   a.http_method   AS httpMethod,
                   a.ip            AS ip,
                   a.detail        AS detail,
                   a.created_at    AS createdAt
            FROM audit_log a
            LEFT JOIN sys_user u ON u.id = a.user_id
            LEFT JOIN project p ON p.id = a.project_id
            WHERE 1 = 1
            <if test='q.projectId != null'> AND a.project_id = #{q.projectId} </if>
            <if test='q.userId != null'> AND a.user_id = #{q.userId} </if>
            <if test='q.module != null and q.module != ""'> AND a.module = #{q.module} </if>
            <if test='q.action != null and q.action != ""'> AND a.action LIKE CONCAT('%', #{q.action}, '%') </if>
            <if test='q.beginTime != null'> AND a.created_at &gt;= #{q.beginTime} </if>
            <if test='q.endTime != null'> AND a.created_at &lt; DATE_ADD(#{q.endTime}, INTERVAL 1 DAY) </if>
            ORDER BY a.id DESC
            </script>
            """)
    Page<AuditLogVO> selectAuditPage(Page<AuditLogVO> page, @Param("q") AuditQuery q);
}
