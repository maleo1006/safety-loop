package com.anxun.safetyloop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserStatusRequest {

    /** 1 启用 / 0 禁用。禁用后该用户所有未过期 token 立即失效（AuthInterceptor 每请求查状态） */
    @NotNull
    @Min(0)
    @Max(1)
    private Integer status;
}
