package com.anxun.safetyloop.notification;

import com.anxun.safetyloop.entity.NotifyRecord;
import com.anxun.safetyloop.vo.NotifyVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface NotificationMapper extends BaseMapper<NotifyRecord> {

    /**
     * 查询指定项目中仍然在岗的指定班组长。
     */
    @Select("""
            SELECT pm.user_id
            FROM project_member pm
            JOIN sys_user u ON u.id = pm.user_id
            WHERE pm.project_id = #{projectId}
              AND pm.user_id = #{userId}
              AND pm.role_code = 'TEAM_LEADER'
              AND pm.team_id = #{teamId}
              AND pm.status = 1
              AND pm.deleted = 0
              AND u.status = 1
              AND u.deleted = 0
            LIMIT 1
            """)
    Long findActiveTeamLeader(
            @Param("projectId") Long projectId,
            @Param("teamId") Long teamId,
            @Param("userId") Long userId
    );


    /**
     * 查询项目内指定角色的所有在岗成员。
     */
    @Select("""
            <script>
            SELECT DISTINCT pm.user_id
            FROM project_member pm
            JOIN sys_user u ON u.id = pm.user_id
            WHERE pm.project_id = #{projectId}
              AND pm.role_code IN
              <foreach collection="roles" item="role"
                       open="(" separator="," close=")">
                  #{role}
              </foreach>
              AND pm.status = 1
              AND pm.deleted = 0
              AND u.status = 1
              AND u.deleted = 0
            </script>
            """)
    List<Long> findActiveUsersByRoles(
            @Param("projectId") Long projectId,
            @Param("roles") List<String> roles
    );


    /**
     * 查询指定用户是否仍然属于项目。
     * 用于通知隐患上报人、最近整改提交人和派发人。
     */
    @Select("""
            <script>
            SELECT DISTINCT pm.user_id
            FROM project_member pm
            JOIN sys_user u ON u.id = pm.user_id
            WHERE pm.project_id = #{projectId}
              AND pm.user_id IN
              <foreach collection="userIds" item="uid"
                       open="(" separator="," close=")">
                  #{uid}
              </foreach>
              AND pm.status = 1
              AND pm.deleted = 0
              AND u.status = 1
              AND u.deleted = 0
            </script>
            """)
    List<Long> findActiveUsersByIds(
            @Param("projectId") Long projectId,
            @Param("userIds") List<Long> userIds
    );


    /**
     * 幂等插入通知。
     *
     * uk_biz_key 冲突时不重复插入。
     */
    @Insert("""
            INSERT INTO notify_record (
                id,
                project_id,
                hazard_id,
                receiver_id,
                type,
                title,
                content,
                channel,
                read_flag,
                biz_key,
                sent_at
            )
            VALUES (
                #{r.id},
                #{r.projectId},
                #{r.hazardId},
                #{r.receiverId},
                #{r.type},
                #{r.title},
                #{r.content},
                #{r.channel},
                #{r.readFlag},
                #{r.bizKey},
                #{r.sentAt}
            )
            ON DUPLICATE KEY UPDATE
                biz_key = VALUES(biz_key)
            """)
    int insertIfAbsent(@Param("r") NotifyRecord record);


    /**
     * 查询当前用户的通知分页。
     */
    @Select("""
            <script>
            SELECT
                id,
                project_id AS projectId,
                hazard_id AS hazardId,
                type,
                title,
                content,
                read_flag AS `read`,
                sent_at AS sentAt
            FROM notify_record
            WHERE receiver_id = #{receiverId}
            <if test="projectId != null">
                AND project_id = #{projectId}
            </if>
            ORDER BY sent_at DESC, id DESC
            </script>
            """)
    Page<NotifyVO> selectMyPage(
            Page<NotifyVO> page,
            @Param("receiverId") Long receiverId,
            @Param("projectId") Long projectId
    );


    /**
     * 当前用户未读数量。
     */
    @Select("""
            <script>
            SELECT COUNT(*)
            FROM notify_record
            WHERE receiver_id = #{receiverId}
              AND read_flag = 0
            <if test="projectId != null">
                AND project_id = #{projectId}
            </if>
            </script>
            """)
    long countUnread(
            @Param("receiverId") Long receiverId,
            @Param("projectId") Long projectId
    );


    /**
     * 标记自己的单条通知已读。
     */
    @Update("""
            UPDATE notify_record
            SET read_flag = 1
            WHERE id = #{id}
              AND receiver_id = #{receiverId}
              AND read_flag = 0
            """)
    int markRead(
            @Param("id") Long id,
            @Param("receiverId") Long receiverId
    );


    /**
     * 当前用户全部通知标记已读。
     */
    @Update("""
            <script>
            UPDATE notify_record
            SET read_flag = 1
            WHERE receiver_id = #{receiverId}
              AND read_flag = 0
            <if test="projectId != null">
                AND project_id = #{projectId}
            </if>
            </script>
            """)
    int markAllRead(
            @Param("receiverId") Long receiverId,
            @Param("projectId") Long projectId
    );
}