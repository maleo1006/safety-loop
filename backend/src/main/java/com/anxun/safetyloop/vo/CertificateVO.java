package com.anxun.safetyloop.vo;

import com.anxun.safetyloop.entity.Certificate;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CertificateVO {

    private Long id;

    private Long projectId;

    private String holderName;

    private String idCardNo;

    private String certType;

    private String certNo;

    private LocalDate issueDate;

    private LocalDate expireDate;

    private Long fileId;

    private Integer warnDays;

    /* 以下三个是算出来的，不入库：存库就得每天刷新，纯属自找麻烦 */
    private Long remainDays;

    private Boolean expired;

    private Boolean warning;

    public static CertificateVO of(Certificate c) {
        CertificateVO vo = new CertificateVO();
        vo.setId(c.getId());
        vo.setProjectId(c.getProjectId());
        vo.setHolderName(c.getHolderName());
        vo.setIdCardNo(c.getIdCardNo());
        vo.setCertType(c.getCertType());
        vo.setCertNo(c.getCertNo());
        vo.setIssueDate(c.getIssueDate());
        vo.setExpireDate(c.getExpireDate());
        vo.setFileId(c.getFileId());
        vo.setWarnDays(c.getWarnDays());
        return vo;
    }
}
