package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 编辑用户资料。用户名不可改（登录身份 + 审计追溯都挂在它上面）；密码走重置接口。
 */
@Data
public class UserUpdateRequest {

    @Size(max = 32)
    private String realName;

    @Size(max = 20)
    private String phone;

    @Size(max = 32)
    private String jobTitle;

    /** 1/0，调整平台管理员身份 */
    private Integer platformAdmin;
}
