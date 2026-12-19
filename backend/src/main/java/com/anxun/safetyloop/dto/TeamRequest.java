package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新建 / 更新班组共用。更新时 leaderUserId、phone 允许为空。
 */
@Data
public class TeamRequest {

    @NotBlank(message = "班组名称不能为空")
    @Size(max = 64, message = "班组名称最长 64 位")
    private String teamName;

    private Long leaderUserId;

    @Size(max = 20)
    private String phone;
}
