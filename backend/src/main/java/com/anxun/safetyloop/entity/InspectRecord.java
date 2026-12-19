package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 复查记录。"第几轮、通过还是驳回、意见、照片"塞进 hazard_flow.remark 会丢结构，
 * 所以单独一张表，报表统计"一次通过率"时直接查这张表。
 */
@Data
@TableName("inspect_record")
public class InspectRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long hazardId;

    /** 第几轮复查，取值同 hazard.rectify_round */
    private Integer round;

    private Long inspectorId;

    /** 1 通过 / 2 驳回 */
    private Integer result;

    private String remark;

    /** 复查照片 fileId 数组，JSON 字符串，如 "[123,456]" */
    private String fileIds;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
