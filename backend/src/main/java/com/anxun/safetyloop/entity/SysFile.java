package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 统一附件表。所有业务（隐患照片、证书扫描件、头像）共用，用 bizType 区分。
 * 存的是 storageKey（对象键），可访问地址靠预签名现取，不落库死链。
 */
@Data
@TableName("sys_file")
public class SysFile {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String fileName;

    /** 对象存储里的 key，如 2026/11/30/xxx.jpg */
    private String storageKey;

    /** 预留直链；私有桶一般留空 */
    private String url;

    private Long fileSize;

    private String mimeType;

    /** 内容摘要，用于秒传/去重；idx_sha256 */
    private String sha256;

    /** HAZARD / CERT / AVATAR */
    private String bizType;

    private Long uploaderId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;
}
