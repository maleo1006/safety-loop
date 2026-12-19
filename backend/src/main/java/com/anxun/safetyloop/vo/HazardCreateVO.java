package com.anxun.safetyloop.vo;

import lombok.Data;

/** 上报隐患的返回（docs/04 §3.3）：hazardId + hazardNo + 初始状态 */
@Data
public class HazardCreateVO {

    private Long hazardId;

    private String hazardNo;

    /** 10 待派发 */
    private Integer status;
}
