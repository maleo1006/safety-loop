package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 隐患与附件的关联表。
 * sys_file 存文件本体，这张表存"这个文件属于哪条隐患的哪一类"。
 * 一个文件可以被多条隐患引用（sha256 秒传会复用同一个 fileId），所以必须单独建关联表。
 */
@Data
@TableName("hazard_file")
public class HazardFile {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long hazardId;

    private Long fileId;

    /** 1 上报 / 2 整改 / 3 复查 */
    private Integer fileType;

    /** 同组照片的展示顺序 */
    private Integer sort;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
