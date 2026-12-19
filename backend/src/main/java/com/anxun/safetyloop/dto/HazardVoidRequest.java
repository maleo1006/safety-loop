package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class HazardVoidRequest {

    @NotBlank(message = "作废原因不能为空")
    @Size(max = 512)
    private String reason;
}
