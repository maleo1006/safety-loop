package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.entity.InspectRecord;
import com.anxun.safetyloop.vo.HazardDetailVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface InspectRecordMapper extends BaseMapper<InspectRecord> {

    @Select("""
            SELECT r.id           AS id,
                   r.round        AS round,
                   r.inspector_id AS inspectorId,
                   u.real_name    AS inspectorName,
                   r.result       AS result,
                   r.remark       AS remark,
                   r.file_ids     AS fileIds,
                   r.created_at   AS createdAt
            FROM inspect_record r
            LEFT JOIN sys_user u ON u.id = r.inspector_id
            WHERE r.hazard_id = #{hazardId}
            ORDER BY r.created_at, r.id
            """)
    List<HazardDetailVO.InspectVO> listByHazardId(@Param("hazardId") Long hazardId);
}
