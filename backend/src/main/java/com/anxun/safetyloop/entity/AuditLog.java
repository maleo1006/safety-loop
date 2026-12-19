package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作审计。只追加、不修改，所以没有 updatedAt / deleted。
 * 表不存在逻辑删除字段，写的时候别用 updateById 去改历史。
 */
@Data
@TableName("audit_log")
public class AuditLog {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 与项目无关的操作（建项目、维护字典）为 null */
    private Long projectId;

    private Long userId;

    /** AUTH / PROJECT / HAZARD / FILE / EXPORT */
    private String module;

    private String action;

    private Long targetId;

    private String requestUri;

    private String httpMethod;

    private String ip;

    /** 变更前后快照，JSON 字符串 */
    private String detail;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
