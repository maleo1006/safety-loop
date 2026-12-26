package com.anxun.safetyloop.messaging.outbox;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Outbox 事件实体。
 *
 * 业务 Service 在原有数据库事务中插入事件，
 * Outbox Relay 后续负责扫描并投递 RabbitMQ。
 *
 * status:
 * 0 - PENDING    待发送
 * 1 - SENT       已发送
 * 2 - FAILED     发送失败，达到最大重试次数
 * 3 - PROCESSING 正在处理
 */
@Data
@TableName("outbox_event")
public class OutboxEvent {

    /**
     * 主键：MyBatis-Plus 雪花 ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 全局唯一事件 ID
     */
    private String eventId;

    /**
     * 聚合类型，例如 HAZARD
     */
    private String aggregateType;

    /**
     * 聚合业务 ID，例如 hazard.id
     */
    private Long aggregateId;

    /**
     * 项目 ID
     */
    private Long projectId;

    /**
     * 事件类型，同时作为 RabbitMQ routingKey
     * 例如 hazard.dispatched
     */
    private String eventType;

    /**
     * 事件消息 JSON
     */
    private String payload;

    /**
     * 发送状态：
     * 0 待发送
     * 1 已发送
     * 2 失败终止
     * 3 处理中
     */
    private Integer status;

    /**
     * 已重试次数
     */
    private Integer retryCount;

    /**
     * 下次允许重试的时间
     */
    private LocalDateTime nextRetryAt;

    /**
     * 处理租约截止时间
     */
    private LocalDateTime lockedUntil;

    /**
     * 最近一次失败原因
     */
    private String lastError;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 发送成功时间
     */
    private LocalDateTime sentAt;
}