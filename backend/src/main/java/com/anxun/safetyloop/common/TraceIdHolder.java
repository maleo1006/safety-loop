package com.anxun.safetyloop.common;

/**
 * traceId 传递：一次请求一个 ID，日志和响应体都带上，前端报错时可直接反查后端日志。
 */
public final class TraceIdHolder {

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private TraceIdHolder() {
    }

    public static void set(String traceId) {
        HOLDER.set(traceId);
    }

    public static String get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
