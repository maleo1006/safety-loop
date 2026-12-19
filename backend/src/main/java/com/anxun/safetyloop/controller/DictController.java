package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.service.DictService;
import com.anxun.safetyloop.vo.DictVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 字典（只读）。前端启动拉全量缓存；页面不硬编码枚举中文，改文案只改库里一行。 */
@RestController
@RequestMapping("/api/dicts")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @GetMapping
    public Result<Map<String, List<DictVO>>> listAll() {
        return Result.ok(dictService.listAll());
    }

    @GetMapping("/{dictType}")
    public Result<List<DictVO>> listByType(@PathVariable String dictType) {
        return Result.ok(dictService.listByType(dictType));
    }
}
