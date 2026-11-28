package com.anxun.safetyloop.security;

/**
 * 当前请求的用户上下文。由 AuthInterceptor 写入，请求结束时清空。
 * 业务代码里用 UserContext.get() 取当前用户，不要从 Controller 参数里传 userId
 * ——参数可以伪造，上下文不行。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser u = HOLDER.get();
        return u == null ? null : u.getUserId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
