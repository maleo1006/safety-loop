package com.anxun.safetyloop.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 隐患详情：主信息 + 时间轴 + 分类照片 + 历次复查。
 * 详情页要一次拿全，避免前端串 4 个接口、还要处理"其中一个失败"的情况。
 */
@Data
public class HazardDetailVO {

    private HazardVO hazard;

    /** 时间轴：上报 → 派发 → 整改 → 复查，每一笔都在 */
    private List<FlowVO> flows;

    /** 照片按 fileType 分组：1 上报 / 2 整改 / 3 复查 */
    private List<FileGroupVO> files;

    private List<InspectVO> inspects;

    @Data
    public static class FlowVO {
        private Long id;
        private String actionCode;
        private String actionName;
        private Integer fromStatus;
        private Integer toStatus;
        private Long operatorId;
        private String operatorName;
        private String operatorRole;
        private String operatorRoleName;
        private String remark;
        private LocalDateTime newDeadline;
        private LocalDateTime createdAt;
    }

    @Data
    public static class FileGroupVO {
        private Integer fileType;
        private String fileTypeName;
        private List<FileItemVO> items;
    }

    @Data
    public static class FileItemVO {
        private Long fileId;
        private String fileName;
        /** 预签名临时地址，1 小时失效；前端不要把 url 存到业务表里 */
        private String url;
    }

    @Data
    public static class InspectVO {
        private Long id;
        private Integer round;
        private Long inspectorId;
        private String inspectorName;
        private Integer result;
        private String resultName;
        private String remark;
        private List<Long> fileIds;
        private LocalDateTime createdAt;
    }
}
