package com.anxun.safetyloop.vo;

import com.anxun.safetyloop.entity.NotifyRecord;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NotifyVO {

    private Long id;

    private Long projectId;

    private Long hazardId;

    private String type;

    private String title;

    private String content;

    /** 前端红点/加粗用 Boolean，不是 0/1 */
    private Boolean read;

    private LocalDateTime sentAt;

    public static NotifyVO of(NotifyRecord nr) {
        NotifyVO vo = new NotifyVO();
        vo.setId(nr.getId());
        vo.setProjectId(nr.getProjectId());
        vo.setHazardId(nr.getHazardId());
        vo.setType(nr.getType());
        vo.setTitle(nr.getTitle());
        vo.setContent(nr.getContent());
        vo.setRead(nr.getReadFlag() != null && nr.getReadFlag() == 1);
        vo.setSentAt(nr.getSentAt());
        return vo;
    }
}
