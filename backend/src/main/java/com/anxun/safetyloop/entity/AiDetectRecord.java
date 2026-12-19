package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 识别记录（V2，YOLO 辅助）。
 *
 * 注意表里没有 hazardId：识别发生在"上报之前"，那时还没有隐患记录，
 * 只有 projectId + fileId。前端把识别结果填进表单，用户提交后才生成 hazard。
 */
@Data
@TableName("ai_detect_record")
public class AiDetectRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long projectId;

    private Long fileId;

    private String modelVersion;

    /** 检测框 + 类别 + 置信度，JSON 字符串 */
    private String resultJson;

    private Integer costMs;

    /** 人工是否采纳：1 采纳 / 0 未采纳 */
    private Integer acceptedFlag;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
