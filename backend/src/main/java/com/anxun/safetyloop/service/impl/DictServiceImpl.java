package com.anxun.safetyloop.service.impl;

import com.anxun.safetyloop.entity.SysDict;
import com.anxun.safetyloop.mapper.SysDictMapper;
import com.anxun.safetyloop.service.DictService;
import com.anxun.safetyloop.vo.DictVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DictServiceImpl implements DictService {

    private final SysDictMapper sysDictMapper;

    @Override
    public Map<String, List<DictVO>> listAll() {
        List<SysDict> all = sysDictMapper.listAll();
        return all.stream()
                .collect(Collectors.groupingBy(SysDict::getDictType,
                        LinkedHashMap::new,
                        Collectors.mapping(DictVO::of, Collectors.toList())));
    }

    @Override
    public List<DictVO> listByType(String dictType) {
        return sysDictMapper.listByType(dictType).stream().map(DictVO::of).collect(Collectors.toList());
    }
}
