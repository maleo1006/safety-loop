package com.anxun.safetyloop.dto;

import com.anxun.safetyloop.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class UserQuery extends PageQuery {

    /** 用户名/姓名/手机号模糊搜索 */
    private String keyword;

    /** 1 启用 / 0 禁用 */
    private Integer status;

    /** 1 只看平台管理员 / 0 只看普通用户 / null 全部 */
    private Integer platformAdmin;
}
