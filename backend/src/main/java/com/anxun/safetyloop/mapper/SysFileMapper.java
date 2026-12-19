package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.entity.SysFile;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysFileMapper extends BaseMapper<SysFile> {

    /** sha256 秒传查重 */
    @Select("SELECT * FROM sys_file WHERE sha256 = #{sha256} AND deleted = 0 LIMIT 1")
    SysFile findBySha256(@Param("sha256") String sha256);
}
