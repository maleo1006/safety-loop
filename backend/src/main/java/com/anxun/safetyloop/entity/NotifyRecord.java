package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内通知。
 *
 * bizKey 上有唯一索引 uk_biz_key，是"幂等键"：定时任务重复跑、消息重投时，
 * 靠它保证同一个人不会收到两条一样的通知。插入撞唯一键就当作"已发过"，静默跳过。
 *
 * 表里没有 createdAt，只有 sentAt：通知以"发出时间"为准，不需要审计字段。
 */
@Data
@TableName("notify_record")
public class NotifyRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long projectId;

    /** 证书预警这类与隐患无关的通知为 null */
    private Long hazardId;

    private Long receiverId;

    /** DEADLINE_24H / OVERDUE / ESCALATE / URGE ... */
    private String type;

    private String title;

    private String content;

    /** 默认 INAPP（站内）；V2 再扩 SMS / WECHAT */
    private String channel;

    /** 0 未读 / 1 已读 */
    private Integer readFlag;

    /** 幂等键：type + 业务id + 接收人 + 轮次，长度上限 96 */
    private String bizKey;

    private LocalDateTime sentAt;
}
