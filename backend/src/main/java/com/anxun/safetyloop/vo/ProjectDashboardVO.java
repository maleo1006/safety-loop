package com.anxun.safetyloop.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 项目工作台（/api/projects/{id}/dashboard）。
 * 统计口径随调用者的数据范围：班组长只看本班组，其他成员看全项目，平台管理员只读同全项目。
 */
@Data
public class ProjectDashboardVO {

    private long total;
    private long pendingDispatch;
    private long rectifying;
    private long pendingInspect;
    private long closed;
    private long voided;
    private long overdue;

    /** 闭环率（0-100，保留 1 位小数） */
    private double closeRate;

    /** {"1": 30, "2": 6}，key 为 level 数字 */
    private Map<String, Long> byLevel;

    /** 按隐患类型 TOP N */
    private List<TypeCount> byType;

    /** 按整改班组 */
    private List<TeamStat> byTeam;

    /** 近 14 天上报/闭环趋势 */
    private List<TrendPoint> trend;

    /** 最近 5 条隐患（摘要） */
    private List<HazardVO> recent;

    /** 当前用户的待办数（班组长=本班组待整改；安全员/监理/经理=待复查；平台管理员=0） */
    private long myTodoCount;

    @Data
    public static class TypeCount {
        private String code;
        private String name;
        private long count;
    }

    @Data
    public static class TeamStat {
        private Long teamId;
        private String teamName;
        private long total;
        private long openCount;
    }

    @Data
    public static class TrendPoint {
        private String date;
        private long report;
        private long close;
    }
}
