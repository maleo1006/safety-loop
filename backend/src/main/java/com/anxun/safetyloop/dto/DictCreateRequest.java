package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DictCreateRequest {

    @NotBlank(message = "dictType 不能为空")
    @Size(max = 32)
    private String dictType;

    @NotBlank(message = "code 不能为空")
    @Size(max = 32)
    private String code;

    @NotBlank(message = "name 不能为空")
    @Size(max = 64)
    private String name;

    private Integer sort;
}
