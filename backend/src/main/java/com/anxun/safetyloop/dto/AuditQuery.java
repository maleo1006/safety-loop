package com.anxun.safetyloop.dto;

import com.anxun.safetyloop.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@EqualsAndHashCode(callSuper = true)
@Data
public class AuditQuery extends PageQuery {

    private Long projectId;

    private Long userId;

    /** AUTH / PROJECT / MEMBER / TEAM / HAZARD / FILE / EXPORT */
    private String module;

    private String action;

    private LocalDate beginTime;

    private LocalDate endTime;
}
