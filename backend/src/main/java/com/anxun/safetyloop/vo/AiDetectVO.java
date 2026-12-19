package com.anxun.safetyloop.vo;

import lombok.Data;

import java.util.List;

/**
 * AI 识别返回。V1 是存根（非真实识别），字段结构先定死，
 * V2 接真模型时只换 Service 实现，前端不用改。
 */
@Data
public class AiDetectVO {

    private Long recordId;

    private Long projectId;

    private Long fileId;

    private String modelVersion;

    /** 识别出的隐患类型字典码，可直接回填表单 */
    private String hazardTypeCode;

    private Integer level;

    private String suggestion;

    private Double confidence;

    private Integer costMs;

    /** 候选类别（多分类时用），V1 为空 */
    private List<String> candidates;
}
