package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HazardDispatchRequest {

    @NotNull(message = "必须指定整改班组")
    private Long teamId;

    @NotNull(message = "必须设置整改期限")
    @Future(message = "整改期限必须晚于当前时间")
    private LocalDateTime deadline;

    @Size(max = 512)
    private String remark;
}
