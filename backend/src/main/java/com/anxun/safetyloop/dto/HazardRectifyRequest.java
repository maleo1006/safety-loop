package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class HazardRectifyRequest {

    @Size(max = 512, message = "整改说明最长 512 字")
    private String remark;

    @NotEmpty(message = "提交整改必须附整改后照片")
    private List<Long> fileIds;
}
