package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.entity.HazardFlow;
import com.anxun.safetyloop.vo.HazardDetailVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface HazardFlowMapper extends BaseMapper<HazardFlow> {

    /**
     * 隐患的完整流转时间线（带操作人姓名）。hazard_flow 无逻辑删除，只有追加。
     */
    @Select("""
            SELECT f.id           AS id,
                   f.action_code  AS actionCode,
                   f.from_status  AS fromStatus,
                   f.to_status    AS toStatus,
                   f.operator_id  AS operatorId,
                   u.real_name    AS operatorName,
                   f.operator_role AS operatorRole,
                   f.remark       AS remark,
                   f.new_deadline AS newDeadline,
                   f.created_at   AS createdAt
            FROM hazard_flow f
            LEFT JOIN sys_user u ON u.id = f.operator_id
            WHERE f.hazard_id = #{hazardId}
            ORDER BY f.created_at, f.id
            """)
    List<HazardDetailVO.FlowVO> listTimeline(@Param("hazardId") Long hazardId);
}
