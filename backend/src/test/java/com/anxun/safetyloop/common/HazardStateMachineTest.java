package com.anxun.safetyloop.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 隐患状态机单测：唯一流转表的合法/非法路径。
 * 这张表是全项目的状态"宪法"，改一行必须跑这里。
 */
class HazardStateMachineTest {

    @Test
    void 主流程_上报到闭环() {
        assertThat(HazardStateMachine.transit(10, "DISPATCH")).isEqualTo(20);
        assertThat(HazardStateMachine.transit(20, "RECTIFY")).isEqualTo(30);
        assertThat(HazardStateMachine.transit(30, "INSPECT_PASS")).isEqualTo(40);
    }

    @Test
    void 驳回重改_回整改中() {
        assertThat(HazardStateMachine.transit(30, "INSPECT_REJECT")).isEqualTo(20);
        assertThat(HazardStateMachine.transit(20, "RECTIFY")).isEqualTo(30);
    }

    @Test
    void 待派发和整改中可作废_闭环纠错作废保留() {
        assertThat(HazardStateMachine.transit(10, "VOID")).isEqualTo(50);
        assertThat(HazardStateMachine.transit(20, "VOID")).isEqualTo(50);
        assertThat(HazardStateMachine.transit(40, "VOID")).isEqualTo(50);
    }

    @Test
    void 已升级可提交整改() {
        assertThat(HazardStateMachine.transit(60, "RECTIFY")).isEqualTo(30);
    }

    @Test
    void 终态和非法动作抛40001() {
        assertThatThrownBy(() -> HazardStateMachine.transit(50, "RECTIFY"))
                .isInstanceOf(BizException.class)
                .satisfies(e -> assertThat(((BizException) e).getCode()).isEqualTo(40001));
        assertThatThrownBy(() -> HazardStateMachine.transit(10, "RECTIFY"))
                .isInstanceOf(BizException.class);
        assertThatThrownBy(() -> HazardStateMachine.transit(30, "VOID"))
                .isInstanceOf(BizException.class); // 待复查不能直接作废
    }

    @Test
    void canTransit与transit一致() {
        assertThat(HazardStateMachine.canTransit(10, "DISPATCH")).isTrue();
        assertThat(HazardStateMachine.canTransit(10, "RECTIFY")).isFalse();
        assertThat(HazardStateMachine.canTransit(50, "VOID")).isFalse(); // 终态
    }

    @Test
    void actionsOf_覆盖催办不换状态() {
        assertThat(HazardStateMachine.actionsOf(20)).contains("URGE", "ESCALATE", "RECTIFY", "VOID");
        assertThat(HazardStateMachine.transit(20, "URGE")).isEqualTo(20); // 催办原地踏步，只写流程日志
        assertThat(HazardStateMachine.actionsOf(50)).isEmpty();
    }
}
