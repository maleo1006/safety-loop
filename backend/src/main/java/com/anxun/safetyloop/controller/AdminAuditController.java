package com.anxun.safetyloop.controller;

import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.common.Result;
import com.anxun.safetyloop.dto.AuditQuery;
import com.anxun.safetyloop.permission.ProjectPermissionService;
import com.anxun.safetyloop.service.AuditService;
import com.anxun.safetyloop.vo.AuditLogVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 平台管理端·审计日志查询（仅平台管理员；审计只读，全系统没有改删接口） */
@RestController
@RequestMapping("/api/admin/audit-logs")
@RequiredArgsConstructor
public class AdminAuditController {

    private final AuditService auditService;
    private final ProjectPermissionService permission;

    @GetMapping
    public Result<PageResult<AuditLogVO>> page(@Valid AuditQuery query) {
        permission.requirePlatformAdmin();
        return Result.ok(auditService.page(query));
    }
}
