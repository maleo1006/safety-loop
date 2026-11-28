package com.anxun.safetyloop.vo;

import lombok.Data;

/**
 * 用户简要信息，供 login / me 接口的 data.user 节点复用。
 * 只放"前端要展示"的字段，不放手机号、密码、platform_admin 等敏感项。
 */
@Data
public class UserBriefVO {

    private Long id;

    private String username;

    private String realName;

    private String jobTitle;

    public static UserBriefVO of(Long id, String username, String realName, String jobTitle) {
        UserBriefVO vo = new UserBriefVO();
        vo.setId(id);
        vo.setUsername(username);
        vo.setRealName(realName);
        vo.setJobTitle(jobTitle);
        return vo;
    }
}
