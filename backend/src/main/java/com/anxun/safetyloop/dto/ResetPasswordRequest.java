package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResetPasswordRequest {

    /** 重置后的新密码。平台管理员重置后线下告知用户 */
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 20, message = "密码 6-20 位")
    private String newPassword;
}
