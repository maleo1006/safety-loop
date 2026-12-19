package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 更新项目。所有字段都可空：传了就覆盖，没传就保持原值。
 *
 * 故意不放 projectCode：它是隐患单号前缀，改了历史单号就全部对不上。
 * 要改编号，等于重新建项目。
 */
@Data
public class ProjectUpdateRequest {

    @Size(max = 64, message = "项目名称最长 64 位")
    private String projectName;

    @Size(max = 255)
    private String address;

    @Size(max = 128)
    private String constructionUnit;

    private Long managerUserId;

    private LocalDate startDate;

    private LocalDate endDate;

    /** 1 在建 / 2 停工 / 3 竣工 */
    @Min(1)
    @Max(3)
    private Integer status;
}
