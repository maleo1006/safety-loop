package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.dto.UserQuery;
import com.anxun.safetyloop.entity.SysUser;
import com.anxun.safetyloop.vo.AdminUserVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户查询（平台管理员用户管理页用）。密码列永不出现在任何 SELECT 里。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("""
            <script>
            SELECT u.id             AS id,
                   u.username       AS username,
                   u.real_name      AS realName,
                   u.phone          AS phone,
                   u.job_title      AS jobTitle,
                   u.status         AS status,
                   u.platform_admin AS platformAdmin,
                   u.created_at     AS createdAt
            FROM sys_user u
            WHERE u.deleted = 0
            <if test='q.keyword != null and q.keyword != ""'>
                AND (u.username LIKE CONCAT('%', #{q.keyword}, '%')
                  OR u.real_name LIKE CONCAT('%', #{q.keyword}, '%')
                  OR u.phone LIKE CONCAT('%', #{q.keyword}, '%'))
            </if>
            <if test='q.status != null'> AND u.status = #{q.status} </if>
            <if test='q.platformAdmin != null'> AND u.platform_admin = #{q.platformAdmin} </if>
            ORDER BY u.id
            </script>
            """)
    Page<AdminUserVO> selectUserPage(Page<AdminUserVO> page, @Param("q") UserQuery q);
}
