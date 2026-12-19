package com.anxun.safetyloop.vo;

import com.anxun.safetyloop.entity.AuditLog;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuditLogVO {

    private Long id;

    private Long projectId;

    /** 项目名（联表翻译，无项目操作为 null） */
    private String projectName;

    private Long userId;

    /** 操作人姓名（联表翻译） */
    private String userName;

    private String module;

    private String action;

    private Long targetId;

    private String requestUri;

    private String httpMethod;

    private String ip;

    private String detail;

    private LocalDateTime createdAt;

    public static AuditLogVO of(AuditLog al) {
        AuditLogVO vo = new AuditLogVO();
        vo.setId(al.getId());
        vo.setProjectId(al.getProjectId());
        vo.setUserId(al.getUserId());
        vo.setModule(al.getModule());
        vo.setAction(al.getAction());
        vo.setTargetId(al.getTargetId());
        vo.setRequestUri(al.getRequestUri());
        vo.setHttpMethod(al.getHttpMethod());
        vo.setIp(al.getIp());
        vo.setDetail(al.getDetail());
        vo.setCreatedAt(al.getCreatedAt());
        return vo;
    }
}
