package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CertificateRequest {

    @NotNull(message = "必须指定项目")
    private Long projectId;

    @NotBlank(message = "持证人姓名不能为空")
    @Size(max = 32)
    private String holderName;

    @Size(max = 32)
    private String idCardNo;

    @NotBlank(message = "证书类型不能为空")
    private String certType;

    @Size(max = 64)
    private String certNo;

    private LocalDate issueDate;

    @NotNull(message = "到期日不能为空")
    private LocalDate expireDate;

    private Long fileId;

    /** 不传按 30 天 */
    private Integer warnDays;
}
