package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 上报隐患。字段与 hazard 表对齐：title + description 是两个字段，别只传一个。
 */
@Data
public class HazardCreateRequest {

    @NotNull(message = "必须指定项目")
    private Long projectId;

    @NotBlank(message = "隐患简述不能为空")
    @Size(max = 128, message = "简述最长 128 字")
    private String title;

    @Size(max = 1024, message = "详细描述最长 1024 字")
    private String description;

    /** 对应 sys_dict(dict_type='hazard_type') */
    @NotBlank(message = "隐患类型不能为空")
    private String hazardTypeCode;

    /** 分项工程，对应 sys_dict(dict_type='part') */
    private String partCode;

    /** 1 一般 / 2 重大 */
    @NotNull
    @Min(1)
    @Max(2)
    private Integer level;

    @Size(max = 255, message = "部位描述最长 255 字")
    private String locationText;

    @DecimalMin(value = "-180.0")
    @DecimalMax(value = "180.0")
    private BigDecimal lng;

    @DecimalMin(value = "-90.0")
    @DecimalMax(value = "90.0")
    private BigDecimal lat;

    /** 上报至少 1 张现场照片：没照片就无法证明隐患真实存在 */
    @NotEmpty(message = "至少上传 1 张现场照片")
    private List<Long> fileIds;

    /** AI 建议快照（JSON 字符串），可选 */
    private String aiSuggested;

    /** 是否采纳了 AI 建议 */
    private Boolean aiAccepted;
}
