package com.anxun.safetyloop.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 隐患报表。数字全部由 SQL 聚合得出，Service 只做拼装，不在内存里遍历几万条算。
 */
@Data
public class HazardStatsVO {

    private long total;

    private long openCount;

    private long closedCount;

    private long overdueCount;

    /** 闭环率（百分比，保留 1 位小数） */
    private double closeRate;

    /** 如 {"待派发":3,"整改中":5,"待复查":2,"已闭环":10} */
    private Map<String, Long> byStatus;

    private List<TypeCount> byType;

    private List<TeamCount> byTeam;

    @Data
    public static class TypeCount {
        private String code;
        private String name;
        private long count;
    }

    @Data
    public static class TeamCount {
        private Long teamId;
        private String teamName;
        private long total;
        private long openCount;
    }
}
