package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MemberAddRequest {

    @NotNull(message = "必须指定用户")
    private Long userId;

    /** MANAGER / SAFETY / TEAM_LEADER / SUPERVISOR（4 个项目角色；平台管理员不是角色。
     *  MANAGER 不在此分配——任命走"项目信息-更换项目经理"） */
    @NotNull(message = "必须指定角色")
    private String roleCode;

    /** 仅 TEAM_LEADER 需要，且必须是本项目班组且负责人一致；其他角色必须为空 */
    private Long teamId;
}
