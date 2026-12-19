package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MemberRoleRequest {

    @NotNull(message = "必须指定角色")
    private String roleCode;

    /** 改成 TEAM_LEADER 时必须给；改成其他角色时必须为空 */
    private Long teamId;
}
