package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ProjectCreateRequest {

    @NotBlank(message = "项目编号不能为空")
    @Size(max = 32, message = "项目编号最长 32 位")
    private String projectCode;

    @NotBlank @Size(max = 64)
    private String projectName;

    @NotNull(message = "必须指定项目经理")
    private Long managerUserId;

    private String address;

    private String constructionUnit;

    private LocalDate startDate;

    private LocalDate endDate;
}
