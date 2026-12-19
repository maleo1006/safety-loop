package com.anxun.safetyloop.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 列表接口的分页基类。查询 DTO 继承它，避免每个 DTO 重复写这两个字段。
 *
 * pageSize 上有 @Max(100)，但 Service 里仍要调 pageSizeOrDefault() 二次兜底：
 * GET 请求走的是 setter 绑定，没加 @Valid 的接口注解不会触发校验。
 */
@Data
public class PageQuery {

    @Min(value = 1, message = "pageNum 从 1 开始")
    private Integer pageNum = 1;

    @Min(value = 1, message = "pageSize 最小 1")
    @Max(value = 100, message = "pageSize 最大 100")
    private Integer pageSize = 10;

    public long pageNumOrDefault() {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }

    public long pageSizeOrDefault() {
        if (pageSize == null || pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }
}
