package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class HazardInspectRequest {

    /** 1 通过 / 2 驳回 */
    @NotNull
    @Min(1)
    @Max(2)
    private Integer result;

    @NotBlank(message = "复查意见不能为空")
    @Size(max = 512)
    private String remark;

    /**
     * 驳回时必填，通过时忽略。
     * 注解表达不了"条件必填"，所以这条规则写在 Service 里校验，别指望 @NotNull 兜住。
     */
    private LocalDateTime newDeadline;

    /** 复查照片，可空 */
    private List<Long> fileIds;
}
