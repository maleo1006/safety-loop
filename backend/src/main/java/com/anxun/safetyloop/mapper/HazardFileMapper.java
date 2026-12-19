package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.entity.HazardFile;
import com.anxun.safetyloop.vo.HazardDetailVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface HazardFileMapper extends BaseMapper<HazardFile> {

    /**
     * 隐患附件（带文件名）。URL 不落库——预签名地址由 Service 按需签发（docs/04 §2.3）。
     */
    @Select("""
            SELECT hf.id        AS id,
                   hf.file_id   AS fileId,
                   hf.file_type AS fileType,
                   hf.sort      AS sort,
                   f.file_name  AS fileName
            FROM hazard_file hf
            JOIN sys_file f ON f.id = hf.file_id
            WHERE hf.hazard_id = #{hazardId}
            ORDER BY hf.file_type, hf.sort, hf.id
            """)
    List<HazardFileItem> listByHazardId(@Param("hazardId") Long hazardId);

    /** 中间结构：fileType + 文件元信息，Service 再分组补 URL */
    @lombok.Data
    class HazardFileItem {
        private Long id;
        private Long fileId;
        private Integer fileType;
        private Integer sort;
        private String fileName;
    }
}
