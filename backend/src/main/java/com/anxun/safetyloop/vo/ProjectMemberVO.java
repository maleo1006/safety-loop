package com.anxun.safetyloop.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ProjectMemberVO {

    private Long userId;

    private String realName;

    private String jobTitle;

    private String phone;

    private String roleCode;

    private String roleName;

    private Long teamId;

    private LocalDateTime joinedAt;
}
