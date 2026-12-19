package com.anxun.safetyloop.common;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 错误码。区间划分见 docs/04-接口契约.md，码值稳定、文案可改。
 *
 * v1.2 起每个码绑定 HTTP 状态码（P0-4）：业务响应体结构不变（code/msg/data/traceId），
 * 但 HTTP 状态码表达真实语义——400 参数错、401 未认证、403 无权限、404 不存在、
 * 409 状态冲突、429 限流、5xx 服务端问题。前端拦截器按 HTTP 状态分流，按 body.code 细分。
 */
public enum ResultCode {

    SUCCESS(0, "ok", 200),

    PARAM_ERROR(10001, "参数校验失败", 400),
    PATH_NOT_FOUND(10002, "请求的接口不存在", 404),
    METHOD_NOT_ALLOWED(10003, "请求方法不支持", 405),

    UNAUTHORIZED(20001, "未登录或登录已失效", 401),
    TOKEN_EXPIRED(20002, "登录已过期，请重新登录", 401),
    NO_PERMISSION(20003, "无权限执行该操作", 403),

    PROJECT_NOT_FOUND(30001, "项目不存在", 404),
    NOT_MEMBER(30002, "您不是该项目成员", 403),
    MEMBER_EXISTS(30003, "该用户已在项目中", 409),
    PROJECT_CODE_DUPLICATED(30004, "项目编号已存在", 409),
    TEAM_HAS_OPEN_HAZARD(30005, "该班组还有未闭环隐患，不能删除", 409),
    USER_NOT_EXIST(30006, "用户不存在", 404),
    USERNAME_EXISTS(30007, "用户名已存在", 409),
    TEAM_NOT_FOUND(30008, "班组不存在", 404),
    TEAM_LEADER_OCCUPIED(30009, "该班组已有其他负责人，请先在班组管理中变更", 409),
    USER_DISABLED(30010, "该用户已被禁用，不能执行此操作", 409),
    TEAM_HAS_MEMBER(30011, "该班组仍有成员，请先调整成员归属", 409),
    MEMBER_IS_MANAGER(30012, "该成员是当前项目经理，请先在项目信息中更换项目经理", 409),

    HAZARD_STATE_NOT_ALLOWED(40001, "当前状态不允许该操作", 409),
    HAZARD_ALREADY_DISPATCHED(40002, "该隐患已被他人处理，请刷新后重试", 409),
    HAZARD_FILE_REQUIRED(40003, "隐患必须有现场照片", 400),
    HAZARD_NOT_FOUND(40004, "隐患不存在", 404),
    HAZARD_NOT_YOURS(40005, "该隐患不在你的责任范围", 403),
    HAZARD_ALREADY_CLOSED(40006, "该隐患已闭环", 409),
    URGE_TOO_FREQUENT(40007, "今天已催办过，请明天再试", 429),
    HAZARD_CONCURRENT_CONFLICT(40008, "操作冲突，该隐患已被他人处理，请刷新后重试", 409),
    DICT_CODE_INVALID(40009, "字典编码不存在", 400),
    TEAM_NOT_IN_PROJECT(40010, "该班组不属于本项目", 400),

    FILE_TOO_LARGE(50001, "文件超出大小限制", 400),
    FILE_TYPE_NOT_ALLOWED(50002, "不支持的文件类型", 400),
    FILE_WRITE_FAILED(50003, "文件存储失败", 500),
    FILE_NOT_FOUND(50004, "文件不存在", 404),
    FILE_UPLOAD_EMPTY(50005, "上传的文件为空", 400),

    AI_NOT_READY(60001, "AI 识别服务未接入", 503),

    SYSTEM_ERROR(90001, "系统繁忙，请稍后重试", 500),
    /** 认证链路依赖的缓存不可用时的 fail-closed 错误（P0-3），不吞异常放行。 */
    CACHE_UNAVAILABLE(90002, "登录状态校验暂不可用，请稍后重试", 503);

    private final int code;
    private final String msg;
    private final int httpStatus;

    private static final Map<Integer, ResultCode> BY_CODE = Stream.of(values())
            .collect(Collectors.toMap(ResultCode::getCode, Function.identity()));

    ResultCode(int code, String msg, int httpStatus) {
        this.code = code;
        this.msg = msg;
        this.httpStatus = httpStatus;
    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    /**
     * 按 code 反查。BizException 允许自定义 msg，但 code 必来自本枚举；
     * 查不到返回 null，调用方自行兜底（视为业务参数类错误，HTTP 400）。
     */
    public static ResultCode fromCode(int code) {
        return BY_CODE.get(code);
    }
}
