package com.anxun.safetyloop.vo;

import com.anxun.safetyloop.entity.SysDict;
import lombok.Data;

@Data
public class DictVO {

    private Long id;

    private String dictType;

    private String code;

    private String name;

    private Integer sort;

    public static DictVO of(SysDict d) {
        DictVO vo = new DictVO();
        vo.setId(d.getId());
        vo.setDictType(d.getDictType());
        vo.setCode(d.getCode());
        vo.setName(d.getName());
        vo.setSort(d.getSort());
        return vo;
    }
}
