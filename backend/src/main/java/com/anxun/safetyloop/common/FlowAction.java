package com.anxun.safetyloop.common;

/**
 * hazard_flow.action_code 取值。写库、查询、导出统一从这里取，禁止手打字符串。
 */
public final class FlowAction {

    public static final String REPORT = "REPORT";
    public static final String DISPATCH = "DISPATCH";
    public static final String RECTIFY = "RECTIFY";
    public static final String INSPECT_PASS = "INSPECT_PASS";
    public static final String INSPECT_REJECT = "INSPECT_REJECT";
    public static final String VOID = "VOID";
    public static final String ESCALATE = "ESCALATE";
    public static final String URGE = "URGE";

    private FlowAction() {
    }

    public static String name(String code) {
        if (code == null) {
            return "";
        }
        return switch (code) {
            case REPORT -> "上报";
            case DISPATCH -> "派发整改";
            case RECTIFY -> "提交整改";
            case INSPECT_PASS -> "复查通过并闭环";
            case INSPECT_REJECT -> "复查驳回";
            case VOID -> "作废";
            case ESCALATE -> "逾期升级";
            case URGE -> "催办";
            default -> code;
        };
    }
}
