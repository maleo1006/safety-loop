package com.anxun.safetyloop.service;

import com.anxun.safetyloop.common.PageResult;
import com.anxun.safetyloop.dto.AuditQuery;
import com.anxun.safetyloop.entity.AuditLog;
import com.anxun.safetyloop.mapper.AuditLogMapper;
import com.anxun.safetyloop.security.UserContext;
import com.anxun.safetyloop.vo.AuditLogVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 操作审计。横切基础设施，不是业务模块，所以不拆接口/实现。
 *
 * 两个职责：
 *   1. record()：业务写操作成功后留痕。**best-effort**——审计失败不回滚业务
 *      （审计是"事后追责"，不能因为它把用户操作搞失败）。
 *   2. page()：平台管理员查询。
 *
 * 审计只追加：本类没有任何 update/delete 能力，DB 层也没有。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogMapper auditLogMapper;
    private final ObjectMapper objectMapper;

    public void record(Long projectId, String module, String action, Long targetId, Object detail) {
        try {
            AuditLog entry = new AuditLog();
            entry.setProjectId(projectId);
            entry.setUserId(UserContext.getUserId());
            entry.setModule(module);
            entry.setAction(action);
            entry.setTargetId(targetId);
            entry.setDetail(toJson(detail));
            fillRequestInfo(entry);
            auditLogMapper.insert(entry);
        } catch (Exception e) {
            log.warn("审计写入失败（不影响业务）module={} action={}: {}", module, action, e.getMessage());
        }
    }

    public PageResult<AuditLogVO> page(AuditQuery q) {
        Page<AuditLogVO> page = new Page<>(q.pageNumOrDefault(), q.pageSizeOrDefault());
        return PageResult.of(auditLogMapper.selectAuditPage(page, q));
    }

    private void fillRequestInfo(AuditLog entry) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            entry.setRequestUri(request.getRequestURI());
            entry.setHttpMethod(request.getMethod());
            entry.setIp(clientIp(request));
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String toJson(Object detail) {
        if (detail == null) {
            return null;
        }
        if (detail instanceof String s) {
            return s;
        }
        try {
            return objectMapper.writeValueAsString(detail);
        } catch (Exception e) {
            return String.valueOf(detail);
        }
    }
}
