package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 隐患流转记录。这张表就是"证据链"：谁在什么时候把状态从哪改到哪、说了什么。
 *
 * 与其它业务表不同，它刻意没有 deleted / updatedAt：
 * 流转日志只能追加，不能改也不能删，删了就等于篡改历史。
 */
@Data
@TableName("hazard_flow")
public class HazardFlow {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long hazardId;

    /** REPORT / DISPATCH / RECTIFY / INSPECT_PASS / INSPECT_REJECT / VOID / ESCALATE / URGE */
    private String actionCode;

    private Integer fromStatus;

    private Integer toStatus;

    /** 库里 NOT NULL；系统动作（定时任务升级）没有操作人，落库前要给一个占位值 */
    private Long operatorId;

    /** 操作时的角色快照，不随人员调岗变化 */
    private String operatorRole;

    private String remark;

    /** 驳回时的新期限；其他动作为 null */
    private LocalDateTime newDeadline;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
