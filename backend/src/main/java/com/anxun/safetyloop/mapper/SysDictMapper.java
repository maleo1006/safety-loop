package com.anxun.safetyloop.mapper;

import com.anxun.safetyloop.entity.SysDict;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysDictMapper extends BaseMapper<SysDict> {

    /**
     * 按类型取启用的字典项。sys_dict 没有 deleted 字段（只有 status），不能加 @TableLogic。
     */
    @Select("""
            SELECT * FROM sys_dict
            WHERE dict_type = #{dictType} AND status = 1
            ORDER BY sort, code
            """)
    List<SysDict> listByType(@Param("dictType") String dictType);

    @Select("SELECT * FROM sys_dict WHERE status = 1 ORDER BY dict_type, sort, code")
    List<SysDict> listAll();
}
