package com.anxun.safetyloop.common;

import lombok.Data;

/**
 * 统一响应体。前端只判断 code，不解析 msg 文案。
 */
@Data
public class Result<T> {

    private int code;
    private String msg;
    private T data;
    private String traceId;

    public static <T> Result<T> ok(T data) {
        Result<T> r = new Result<>();
        r.setCode(ResultCode.SUCCESS.getCode());
        r.setMsg(ResultCode.SUCCESS.getMsg());
        r.setData(data);
        r.setTraceId(TraceIdHolder.get());
        return r;
    }

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> fail(int code, String msg) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMsg(msg);
        r.setTraceId(TraceIdHolder.get());
        return r;
    }

    public static <T> Result<T> fail(ResultCode rc) {
        return fail(rc.getCode(), rc.getMsg());
    }
}
