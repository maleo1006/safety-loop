package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.common.HazardStatus;
import com.anxun.safetyloop.dto.HazardQuery;
import com.anxun.safetyloop.vo.HazardVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.anxun.safetyloop.entity.Hazard;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 隐患查询。列表/待办/统计全部在 SQL 层完成（含班组长行级过滤 P1-2：assignee_team_id 条件由 Service
 * 根据数据范围强制注入，前端传什么都没用）。
 */
@Mapper
public interface HazardMapper extends BaseMapper<Hazard> {

    String OPEN_STATUS_IN = HazardStatus.PENDING_DISPATCH + "," + HazardStatus.RECTIFYING + ","
            + HazardStatus.PENDING_INSPECT + "," + HazardStatus.ESCALATED;

    /**
     * 隐患列表：分页 + 多维筛选 + 联表翻译（字典名/班组名/人名都由 SQL 出，不内存翻译）。
     * dynamic 条件用 &lt;script&gt;（MyBatis 注解动态 SQL），分页由 MP PaginationInnerInterceptor 接管。
     */
    @Select("""
            <script>
            SELECT h.id                  AS id,
                   h.project_id          AS projectId,
                   h.hazard_no           AS hazardNo,
                   h.title               AS title,
                   h.description         AS description,
                   h.hazard_type_code    AS hazardTypeCode,
                   h.part_code           AS partCode,
                   h.level               AS level,
                   h.location_text       AS locationText,
                   h.lng                 AS lng,
                   h.lat                 AS lat,
                   h.report_user_id      AS reportUserId,
                   h.report_time         AS reportTime,
                   h.status              AS status,
                   h.assignee_user_id    AS assigneeUserId,
                   h.assignee_team_id    AS assigneeTeamId,
                   h.deadline            AS deadline,
                   h.rectify_round       AS rectifyRound,
                   h.overdue_flag        AS overdueFlag,
                   h.escalate_flag       AS escalateFlag,
                   h.void_reason         AS voidReason,
                   h.closed_time         AS closedTime,
                   h.created_at          AS createdAt,
                   u.real_name           AS reportUserName,
                   t.team_name           AS assigneeTeamName,
                   l.real_name           AS assigneeUserName,
                   dt.name               AS hazardTypeName,
                   dp.name               AS partName
            FROM hazard h
            LEFT JOIN sys_user u ON u.id = h.report_user_id
            LEFT JOIN project_team t ON t.id = h.assignee_team_id
            LEFT JOIN sys_user l ON l.id = h.assignee_user_id
            LEFT JOIN sys_dict dt ON dt.dict_type = 'hazard_type' AND dt.code = h.hazard_type_code
            LEFT JOIN sys_dict dp ON dp.dict_type = 'part' AND dp.code = h.part_code
            WHERE h.deleted = 0
            <if test='q.projectId != null'> AND h.project_id = #{q.projectId} </if>
            <if test='q.status != null'> AND h.status = #{q.status} </if>
            <if test='q.level != null'> AND h.level = #{q.level} </if>
            <if test='q.hazardTypeCode != null and q.hazardTypeCode != ""'> AND h.hazard_type_code = #{q.hazardTypeCode} </if>
            <if test='q.partCode != null and q.partCode != ""'> AND h.part_code = #{q.partCode} </if>
            <if test='q.assigneeTeamId != null'> AND h.assignee_team_id = #{q.assigneeTeamId} </if>
            <if test='q.reportFrom != null'> AND h.report_time &gt;= #{q.reportFrom} </if>
            <if test='q.reportTo != null'> AND h.report_time &lt; DATE_ADD(#{q.reportTo}, INTERVAL 1 DAY) </if>
            <if test='q.overdueOnly != null and q.overdueOnly'>
                AND h.deadline IS NOT NULL AND h.deadline &lt; NOW()
                AND h.status IN (""" + OPEN_STATUS_IN + """
                )
            </if>
            <if test='q.keyword != null and q.keyword != ""'>
                AND (h.hazard_no LIKE CONCAT('%', #{q.keyword}, '%')
                  OR h.title LIKE CONCAT('%', #{q.keyword}, '%')
                  OR h.description LIKE CONCAT('%', #{q.keyword}, '%')
                  OR h.location_text LIKE CONCAT('%', #{q.keyword}, '%'))
            </if>
            ORDER BY h.report_time DESC, h.id DESC
            </script>
            """)
    Page<HazardVO> selectHazardPage(Page<HazardVO> page, @Param("q") HazardQuery q);

    /**
     * 我的待办（docs/04 §3.15）：
     * 班组长 → 本班组 status IN (20,60)；其余项目角色 → status = 30 待复查。
     * teamId 传 null 即"待复查"视角。排序：期限升序，逾期的天然排最前。
     */
    @Select("""
            <script>
            SELECT h.id                  AS id,
                   h.project_id          AS projectId,
                   h.hazard_no           AS hazardNo,
                   h.title               AS title,
                   h.description         AS description,
                   h.hazard_type_code    AS hazardTypeCode,
                   h.part_code           AS partCode,
                   h.level               AS level,
                   h.location_text       AS locationText,
                   h.lng                 AS lng,
                   h.lat                 AS lat,
                   h.report_user_id      AS reportUserId,
                   h.report_time         AS reportTime,
                   h.status              AS status,
                   h.assignee_user_id    AS assigneeUserId,
                   h.assignee_team_id    AS assigneeTeamId,
                   h.deadline            AS deadline,
                   h.rectify_round       AS rectifyRound,
                   h.overdue_flag        AS overdueFlag,
                   h.escalate_flag       AS escalateFlag,
                   h.void_reason         AS voidReason,
                   h.closed_time         AS closedTime,
                   h.created_at          AS createdAt,
                   u.real_name           AS reportUserName,
                   t.team_name           AS assigneeTeamName,
                   l.real_name           AS assigneeUserName,
                   dt.name               AS hazardTypeName,
                   dp.name               AS partName
            FROM hazard h
            LEFT JOIN sys_user u ON u.id = h.report_user_id
            LEFT JOIN project_team t ON t.id = h.assignee_team_id
            LEFT JOIN sys_user l ON l.id = h.assignee_user_id
            LEFT JOIN sys_dict dt ON dt.dict_type = 'hazard_type' AND dt.code = h.hazard_type_code
            LEFT JOIN sys_dict dp ON dp.dict_type = 'part' AND dp.code = h.part_code
            WHERE h.deleted = 0
              AND h.project_id = #{projectId}
            <choose>
                <when test='teamId != null'>
                    AND h.assignee_team_id = #{teamId}
                    AND h.status IN (20, 60)
                </when>
                <otherwise>
                    AND h.status = 30
                </otherwise>
            </choose>
            ORDER BY h.deadline ASC, h.id DESC
            </script>
            """)
    Page<HazardVO> selectTodoPage(Page<HazardVO> page, @Param("projectId") Long projectId,
                                  @Param("teamId") Long teamId);

    /** 按状态计数（统计/看板/工作台共用）。teamId 非空时即班组长行级过滤。 */
    @Select("""
            <script>
            SELECT h.status AS item, COUNT(*) AS cnt
            FROM hazard h
            WHERE h.deleted = 0 AND h.project_id = #{projectId}
            <if test='teamId != null'> AND h.assignee_team_id = #{teamId} </if>
            GROUP BY h.status
            </script>
            """)
    List<ItemCount> countByStatus(@Param("projectId") Long projectId, @Param("teamId") Long teamId);

    /** 按类型计数 */
    @Select("""
            <script>
            SELECT h.hazard_type_code AS item, COUNT(*) AS cnt
            FROM hazard h
            WHERE h.deleted = 0 AND h.project_id = #{projectId}
            <if test='teamId != null'> AND h.assignee_team_id = #{teamId} </if>
            GROUP BY h.hazard_type_code
            </script>
            """)
    List<ItemCount> countByType(@Param("projectId") Long projectId, @Param("teamId") Long teamId);

    /** 按风险等级计数 */
    @Select("""
            <script>
            SELECT h.level AS item, COUNT(*) AS cnt
            FROM hazard h
            WHERE h.deleted = 0 AND h.project_id = #{projectId}
            <if test='teamId != null'> AND h.assignee_team_id = #{teamId} </if>
            GROUP BY h.level
            </script>
            """)
    List<ItemCount> countByLevel(@Param("projectId") Long projectId, @Param("teamId") Long teamId);

    /** 按整改班组计数（总量 + 未闭环量） */
    @Select("""
            <script>
            SELECT h.assignee_team_id AS teamId, t.team_name AS teamName,
                   COUNT(*) AS total,
                   SUM(CASE WHEN h.status IN (""" + OPEN_STATUS_IN + """
                   ) THEN 1 ELSE 0 END) AS openCount
            FROM hazard h
            LEFT JOIN project_team t ON t.id = h.assignee_team_id
            WHERE h.deleted = 0 AND h.project_id = #{projectId}
            <if test='teamId != null'> AND h.assignee_team_id = #{teamId} </if>
            GROUP BY h.assignee_team_id, t.team_name
            </script>
            """)
    List<TeamCount> countByTeam(@Param("projectId") Long projectId, @Param("teamId") Long teamId);

    /** 逾期未闭环数 */
    @Select("""
            <script>
            SELECT COUNT(*) FROM hazard h
            WHERE h.deleted = 0 AND h.project_id = #{projectId}
              AND h.deadline IS NOT NULL AND h.deadline &lt; NOW()
              AND h.status IN (""" + OPEN_STATUS_IN + """
              )
            <if test='teamId != null'> AND h.assignee_team_id = #{teamId} </if>
            </script>
            """)
    long countOverdue(@Param("projectId") Long projectId, @Param("teamId") Long teamId);

    /** 近 N 天上报/闭环趋势（工作台折线图）。非 script 的 @Select 原样下发，转义符不能用 */
    @Select("""
            SELECT DATE(h.report_time) AS day, COUNT(*) AS cnt
            FROM hazard h
            WHERE h.deleted = 0 AND h.project_id = #{projectId}
              AND h.report_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY)
            GROUP BY DATE(h.report_time)
            """)
    List<DayCount> countReportTrend(@Param("projectId") Long projectId, @Param("days") int days);

    @Select("""
            SELECT DATE(h.closed_time) AS day, COUNT(*) AS cnt
            FROM hazard h
            WHERE h.deleted = 0 AND h.project_id = #{projectId}
              AND h.closed_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY)
            GROUP BY DATE(h.closed_time)
            """)
    List<DayCount> countCloseTrend(@Param("projectId") Long projectId, @Param("days") int days);

    /** 班组是否有未闭环隐患（删班组前的守卫） */
    @Select("""
            SELECT COUNT(*) FROM hazard
            WHERE deleted = 0 AND assignee_team_id = #{teamId}
              AND status IN (""" + OPEN_STATUS_IN + """
              )
            """)
    int countOpenByTeam(@Param("teamId") Long teamId);

    /** 单号唯一性兜底检查（序号缓存重启后可能回卷） */
    @Select("SELECT COUNT(*) FROM hazard WHERE hazard_no = #{hazardNo} AND deleted = 0")
    int existsByNo(@Param("hazardNo") String hazardNo);

    /** 成员名下未闭环隐患数（成员离场时审计用） */
    @Select("""
            SELECT COUNT(*) FROM hazard
            WHERE deleted = 0 AND assignee_user_id = #{userId}
              AND status IN (""" + OPEN_STATUS_IN + """
              )
            """)
    int countOpenByAssignee(@Param("userId") Long userId);

    /** 单条隐患（带翻译字段，详情页用） */
    @Select("""
            SELECT h.id                  AS id,
                   h.project_id          AS projectId,
                   h.hazard_no           AS hazardNo,
                   h.title               AS title,
                   h.description         AS description,
                   h.hazard_type_code    AS hazardTypeCode,
                   h.part_code           AS partCode,
                   h.level               AS level,
                   h.location_text       AS locationText,
                   h.lng                 AS lng,
                   h.lat                 AS lat,
                   h.report_user_id      AS reportUserId,
                   h.report_time         AS reportTime,
                   h.status              AS status,
                   h.assignee_user_id    AS assigneeUserId,
                   h.assignee_team_id    AS assigneeTeamId,
                   h.deadline            AS deadline,
                   h.rectify_round       AS rectifyRound,
                   h.overdue_flag        AS overdueFlag,
                   h.escalate_flag       AS escalateFlag,
                   h.void_reason         AS voidReason,
                   h.closed_time         AS closedTime,
                   h.created_at          AS createdAt,
                   u.real_name           AS reportUserName,
                   t.team_name           AS assigneeTeamName,
                   l.real_name           AS assigneeUserName,
                   dt.name               AS hazardTypeName,
                   dp.name               AS partName
            FROM hazard h
            LEFT JOIN sys_user u ON u.id = h.report_user_id
            LEFT JOIN project_team t ON t.id = h.assignee_team_id
            LEFT JOIN sys_user l ON l.id = h.assignee_user_id
            LEFT JOIN sys_dict dt ON dt.dict_type = 'hazard_type' AND dt.code = h.hazard_type_code
            LEFT JOIN sys_dict dp ON dp.dict_type = 'part' AND dp.code = h.part_code
            WHERE h.deleted = 0 AND h.id = #{id}
            """)
    HazardVO selectHazardDetail(@Param("id") Long id);

    @Data
    class ItemCount {
        /** 状态码 / 字典码 / 等级数字（Map 的 key，聚合维度） */
        private String item;
        private long cnt;
    }

    @Data
    class TeamCount {
        private Long teamId;
        private String teamName;
        private long total;
        private long openCount;
    }

    @Data
    class DayCount {
        private java.time.LocalDate day;
        private long cnt;
    }
}
