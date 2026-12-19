package com.anxun.safetyloop.common;

import java.util.Map;
import java.util.Set;

/**
 * 隐患状态机：全项目唯一允许的流转表。
 *
 * 为什么做成一张 Map 而不是在各 Service 里 if-else：
 *   1) 加一条流转只改这里一行，不会漏改；
 *   2) 前端"该显示哪些按钮"可以直接由 actionsOf(status) 返回，不用前端再抄一遍规则；
 *   3) 半年后回头看"30 能不能直接作废"，看这一处就有答案。
 *
 * 任何 setStatus 之前必须先过 transit(from, action)，不合法直接 40001。
 */
public final class HazardStateMachine {

    public static final String DISPATCH = FlowAction.DISPATCH;
    public static final String RECTIFY = FlowAction.RECTIFY;
    public static final String INSPECT_PASS = FlowAction.INSPECT_PASS;
    public static final String INSPECT_REJECT = FlowAction.INSPECT_REJECT;
    public static final String VOID = FlowAction.VOID;
    public static final String ESCALATE = FlowAction.ESCALATE;
    public static final String URGE = FlowAction.URGE;

    /** from 状态 -> (动作 -> to 状态) */
    private static final Map<Integer, Map<String, Integer>> TABLE = Map.of(
            HazardStatus.PENDING_DISPATCH, Map.of(
                    DISPATCH, HazardStatus.RECTIFYING,
                    VOID, HazardStatus.VOID),
            HazardStatus.RECTIFYING, Map.of(
                    RECTIFY, HazardStatus.PENDING_INSPECT,
                    VOID, HazardStatus.VOID,
                    URGE, HazardStatus.RECTIFYING,
                    ESCALATE, HazardStatus.ESCALATED),
            HazardStatus.PENDING_INSPECT, Map.of(
                    INSPECT_PASS, HazardStatus.CLOSED,
                    INSPECT_REJECT, HazardStatus.RECTIFYING),
            // 已闭环原则上不再动；留 VOID 只为"录错项目"这类事后纠错。
            // 不想留这个口子就把下面这一行删掉。
            HazardStatus.CLOSED, Map.of(
                    VOID, HazardStatus.VOID),
            HazardStatus.ESCALATED, Map.of(
                    RECTIFY, HazardStatus.PENDING_INSPECT)
    );

    private HazardStateMachine() {
    }

    /**
     * 校验并返回目标状态。不合法抛 40001，文案带"当前状态 + 动作"，前端可直接展示。
     */
    public static int transit(Integer from, String action) {
        Map<String, Integer> actions = TABLE.get(from);
        if (actions == null) {
            throw new BizException(ResultCode.HAZARD_STATE_NOT_ALLOWED,
                    "状态【" + HazardStatus.name(from) + "】已是终态，不能再操作");
        }
        Integer to = actions.get(action);
        if (to == null) {
            throw new BizException(ResultCode.HAZARD_STATE_NOT_ALLOWED,
                    "当前状态【" + HazardStatus.name(from) + "】不允许执行【" + FlowAction.name(action) + "】");
        }
        return to;
    }

    /** 只判断不改状态，给"按钮显隐""预校验"用 */
    public static boolean canTransit(Integer from, String action) {
        Map<String, Integer> actions = TABLE.get(from);
        return actions != null && actions.containsKey(action);
    }

    /** 当前状态允许的全部动作，直接塞进 HazardVO.actions 给前端 */
    public static Set<String> actionsOf(Integer from) {
        Map<String, Integer> actions = TABLE.get(from);
        return actions == null ? Set.of() : actions.keySet();
    }
}
