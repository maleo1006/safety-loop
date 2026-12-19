package com.anxun.safetyloop.vo;

import com.anxun.safetyloop.common.HazardStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 隐患列表项 / 统一返回结构。
 * statusName、overdue 等是"算出来的"，Service 里统一 fill 后再返回，
 * 前端不要自己按数字翻译，否则规则一改就两处不一致。
 */
@Data
public class HazardVO {

    private Long id;

    private Long projectId;

    private String hazardNo;

    private String title;

    private String description;

    private String hazardTypeCode;

    private String hazardTypeName;

    private String partCode;

    private String partName;

    /** 1 一般 / 2 重大 */
    private Integer level;

    private String levelName;

    private String locationText;

    private BigDecimal lng;

    private BigDecimal lat;

    private Integer status;

    private String statusName;

    private Long reportUserId;

    private String reportUserName;

    private LocalDateTime reportTime;

    private Long assigneeUserId;

    private String assigneeUserName;

    private Long assigneeTeamId;

    private String assigneeTeamName;

    private LocalDateTime deadline;

    private Integer rectifyRound;

    private Boolean overdue;

    private Boolean escalated;

    private LocalDateTime closedTime;

    /** 作废原因（status=50 时展示） */
    private String voidReason;

    private LocalDateTime createdAt;

    /** 当前状态允许的动作，前端据此显隐按钮，不要在页面里再抄一遍状态机 */
    private List<String> actions;

    public static String levelName(Integer level) {
        if (level == null) {
            return "";
        }
        return level == 2 ? "重大" : "一般";
    }

    public static String statusName(Integer status) {
        return HazardStatus.name(status);
    }
}
