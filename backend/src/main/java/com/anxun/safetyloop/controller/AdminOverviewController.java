package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.service.AdminOverviewService;
import com.anxun.safetyloop.vo.OverviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 平台总览（仅平台管理员）：项目/用户台账统计 + 最近平台操作。不出现任何业务写操作。 */
@RestController
@RequestMapping("/api/admin/overview")
@RequiredArgsConstructor
public class AdminOverviewController {

    private final AdminOverviewService adminOverviewService;

    @GetMapping
    public Result<OverviewVO> overview() {
        return Result.ok(adminOverviewService.overview());
    }
}
