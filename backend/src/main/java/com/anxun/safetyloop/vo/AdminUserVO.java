package com.anxun.safetyloop.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 平台用户管理列表项。绝不包含 password（该列根本不进 SELECT）。
 */
@Data
public class AdminUserVO {

    private Long id;

    private String username;

    private String realName;

    private String phone;

    private String jobTitle;

    /** 1 启用 / 0 禁用 */
    private Integer status;

    /** 1 平台管理员 */
    private Integer platformAdmin;

    private LocalDateTime createdAt;
}
