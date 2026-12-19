package com.anxun.safetyloop.service;

import com.anxun.safetyloop.vo.DictVO;

import java.util.List;
import java.util.Map;

/** 字典只读。前端启动时一次性拉全量缓存，页面不再硬编码中文枚举。 */
public interface DictService {

    Map<String, List<DictVO>> listAll();

    List<DictVO> listByType(String dictType);
}
