package com.anxun.safetyloop.dto;

import com.anxun.safetyloop.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 隐患列表 / 待办 / 导出 共用的查询条件。
 * GET 请求由 Spring 按参数名自动绑定，字段名即参数名。
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class HazardQuery extends PageQuery {

    private Long projectId;

    /** 10/20/30/40/50/60 */
    private Integer status;

    /** 1 一般 / 2 重大 */
    private Integer level;

    private String hazardTypeCode;

    private String partCode;

    /** 模糊搜单号 / 简述 / 描述 */
    private String keyword;

    /** 班组长视角会被 Service 强制改写成本人 teamId，前端传了也无效 */
    private Long assigneeTeamId;

    /** 只看逾期未闭环 */
    private Boolean overdueOnly;

    private LocalDate reportFrom;

    private LocalDate reportTo;
}
