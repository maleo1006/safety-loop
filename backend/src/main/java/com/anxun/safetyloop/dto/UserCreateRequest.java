package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserCreateRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 32, message = "用户名 3-32 位")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "用户名只能包含字母、数字、下划线")
    private String username;

    @NotBlank(message = "初始密码不能为空")
    @Size(min = 6, max = 20, message = "密码 6-20 位")
    private String password;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 32)
    private String realName;

    @Size(max = 20)
    private String phone;

    @Size(max = 32)
    private String jobTitle;

    /** 1 = 平台管理员。创建后仍可在用户管理中调整 */
    private Integer platformAdmin;
}
