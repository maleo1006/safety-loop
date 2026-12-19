package com.anxun.safetyloop.common;

import java.util.Set;

/**
 * 隐患状态常量。数字不能改：库里已有数据、前端按数字判断显隐。
 *
 * 10 待派发 / 20 整改中 / 30 待复查 / 40 已闭环 / 50 已作废 / 60 已升级
 */
public final class HazardStatus {

    public static final int PENDING_DISPATCH = 10;
    public static final int RECTIFYING = 20;
    public static final int PENDING_INSPECT = 30;
    public static final int CLOSED = 40;
    public static final int VOID = 50;
    public static final int ESCALATED = 60;

    /** 未闭环集合：统计逾期、判断"班组能不能删"都用它，别再各处手写 in(10,20,30,60) */
    public static final Set<Integer> OPEN_STATUS =
            Set.of(PENDING_DISPATCH, RECTIFYING, PENDING_INSPECT, ESCALATED);

    private HazardStatus() {
    }

    public static String name(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case PENDING_DISPATCH -> "待派发";
            case RECTIFYING -> "整改中";
            case PENDING_INSPECT -> "待复查";
            case CLOSED -> "已闭环";
            case VOID -> "已作废";
            case ESCALATED -> "已升级";
            default -> "未知";
        };
    }
}
