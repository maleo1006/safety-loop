package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 特种作业人员证书。
 * expireDate 在库里是 NOT NULL：没有到期日就没法预警，录入时不允许留空。
 */
@Data
@TableName("certificate")
public class Certificate {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long projectId;

    private String holderName;

    /** 身份证号，V1 明文，V2 要做加密存储（schema 注释已标注） */
    private String idCardNo;

    /** 塔吊 / 电工 / 焊工 / 架子工 */
    private String certType;

    private String certNo;

    private LocalDate issueDate;

    private LocalDate expireDate;

    private Long fileId;

    /** 到期前 N 天开始预警，默认 30 */
    private Integer warnDays;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
