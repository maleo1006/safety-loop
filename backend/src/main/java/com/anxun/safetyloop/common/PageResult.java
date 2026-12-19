package com.anxun.safetyloop.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;

/**
 * 统一分页返回，字段与《04-接口契约》1.3 一致：total / pageNum / pageSize / list。
 *
 * total 故意用原始 long：JacksonConfig 只把包装类型 Long 转字符串，
 * 原始 long 仍是数字，前端算总页数不会被 "36" 这种字符串坑到。
 */
@Data
public class PageResult<T> {

    private long total;

    private long pageNum;

    private long pageSize;

    private List<T> list;

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> r = new PageResult<>();
        r.setTotal(page.getTotal());
        r.setPageNum(page.getCurrent());
        r.setPageSize(page.getSize());
        r.setList(page.getRecords());
        return r;
    }

    public static <T> PageResult<T> of(long total, long pageNum, long pageSize, List<T> list) {
        PageResult<T> r = new PageResult<>();
        r.setTotal(total);
        r.setPageNum(pageNum);
        r.setPageSize(pageSize);
        r.setList(list);
        return r;
    }
}
