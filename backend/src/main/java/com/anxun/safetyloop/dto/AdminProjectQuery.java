package com.anxun.safetyloop.dto;

import com.anxun.safetyloop.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class AdminProjectQuery extends PageQuery {

    /** 项目编号/名称模糊搜索 */
    private String keyword;

    /** 1 在建 / 2 停工 / 3 竣工 */
    private Integer status;
}
