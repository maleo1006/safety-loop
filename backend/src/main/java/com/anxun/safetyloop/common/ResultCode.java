package com.anxun.safetyloop.common;

/**
 * 错误码。区间划分见 docs/04-接口契约.md，码值稳定、文案可改。
 */
public enum ResultCode {

    SUCCESS(0, "ok"),

    PARAM_ERROR(10001, "参数校验失败"),

    UNAUTHORIZED(20001, "未登录或登录已失效"),
    TOKEN_EXPIRED(20002, "登录已过期，请重新登录"),
    NO_PERMISSION(20003, "无权限执行该操作"),

    PROJECT_NOT_FOUND(30001, "项目不存在"),
    NOT_MEMBER(30002, "您不是该项目成员"),

    HAZARD_STATE_NOT_ALLOWED(40001, "当前状态不允许该操作"),
    HAZARD_ALREADY_DISPATCHED(40002, "该隐患已被他人派发"),
    HAZARD_FILE_REQUIRED(40003, "隐患必须有现场照片"),

    FILE_TOO_LARGE(50001, "文件超出大小限制"),
    FILE_TYPE_NOT_ALLOWED(50002, "不支持的文件类型"),

    SYSTEM_ERROR(90001, "系统繁忙，请稍后重试");

    private final int code;
    private final String msg;

    ResultCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }
}
