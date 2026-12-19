package com.anxun.safetyloop.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 隐患主表。字段严格对齐 sql/schema.sql 的 hazard 表。
 *
 * 注意两个容易写错的点：
 *   1) 库里是 title + description 两个字段，不是只有一个 description；
 *   2) 分项工程字段叫 part_code，不是 hazard_part_code。
 */
@Data
@TableName("hazard")
public class Hazard {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 业务单号，如 CE0120261130001；uk_hazard_no 唯一索引兜底 */
    private String hazardNo;

    private Long projectId;

    /** 隐患简述，列表页展示这一条就够 */
    private String title;

    /** 详细描述，可空 */
    private String description;

    /** 隐患类型字典码，对应 sys_dict(dict_type='hazard_type') */
    private String hazardTypeCode;

    /** 分项工程字典码 */
    private String partCode;

    /** 1 一般 / 2 重大 */
    private Integer level;

    /** 部位的文字描述，如"3号楼东侧外脚手架" */
    private String locationText;

    private BigDecimal lng;

    private BigDecimal lat;

    private Long reportUserId;

    private LocalDateTime reportTime;

    /** 10/20/30/40/50/60，见 HazardStatus */
    private Integer status;

    /** 当前责任班组长（派发时从 project_team.leader_user_id 带过来） */
    private Long assigneeUserId;

    private Long assigneeTeamId;

    private LocalDateTime deadline;

    /** 整改轮次：被驳回一次 +1 */
    private Integer rectifyRound;

    /** 整改资金（"五定"之一，选填） */
    private BigDecimal rectifyFund;

    /** 0/1，定时任务刷 */
    private Integer overdueFlag;

    /** 0/1 */
    private Integer escalateFlag;

    private LocalDateTime escalatedTime;

    private LocalDateTime closedTime;

    private String voidReason;

    /** AI 建议快照（JSON 字符串）；采纳与否看 aiAccepted */
    private String aiSuggested;

    /** 1 采纳 / 0 未采纳 */
    private Integer aiAccepted;

    /**
     * 乐观锁字段。
     * 必须配合 MybatisPlusConfig 里的 OptimisticLockerInnerInterceptor 才生效，
     * 否则 updateById 不会带 version 条件，并发派发挡不住。
     */
    @Version
    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(fill = FieldFill.INSERT)
    private Long createdBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedBy;

    @TableLogic
    private Integer deleted;
}
