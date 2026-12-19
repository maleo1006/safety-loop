package com.anxun.safetyloop.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 平台总览（/api/admin/overview）。只读统计 + 最近操作，不含任何业务写入口。
 */
@Data
public class OverviewVO {

    private ProjectStat projects;

    private UserStat users;

    /** 最近 10 条平台审计（平台管理员视角的"最近动态"） */
    private List<AuditLogVO> recentAudits;

    @Data
    public static class ProjectStat {
        private long total;
        /** {"在建": 12, "停工": 2, "竣工": 3} */
        private Map<String, Long> byStatus;
    }

    @Data
    public static class UserStat {
        private long total;
        private long enabled;
        private long disabled;
        private long platformAdminCount;
    }
}
