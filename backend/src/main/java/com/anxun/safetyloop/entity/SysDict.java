package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 字典项。
 *
 * 特别注意：这张表**没有 deleted 字段**，只有 status（1 启用 / 0 停用）。
 * 所以这里不能加 @TableLogic —— 加了 MP 会自动拼 "AND deleted = 0"，
 * 直接报 Unknown column 'deleted'，而且报错在建表结构对不上时才暴露，很难查。
 *
 * 停用字典的正确姿势：status 改 0，历史数据仍能按 code 查到 name。
 */
@Data
@TableName("sys_dict")
public class SysDict {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** hazard_type / part / role / cert_type ... */
    private String dictType;

    private String code;

    private String name;

    private Integer sort;

    /** 1 启用 / 0 停用 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
