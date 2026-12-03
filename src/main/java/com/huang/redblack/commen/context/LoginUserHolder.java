package com.huang.redblack.commen.context;

import com.huang.redblack.commen.constant.ExceptionConstant;

/**
 * 当前登录用户的 ThreadLocal 持有器
 * <p>
 * AuthInterceptor 在 preHandle 写入、afterCompletion 清理，
 * Controller/Service 层直接取用，避免层层传 request。
 */
public final class LoginUserHolder {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private LoginUserHolder() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    /**
     * 获取当前登录用户，未登录时抛 401
     */
    public static LoginUser require() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new com.huang.redblack.commen.exception.BusinessException(
                    ExceptionConstant.UNAUTHORIZED, ExceptionConstant.MSG_TOKEN_MISSING);
        }
        return user;
    }

    /**
     * 获取当前登录用户，可能为 null（仅用于不强制登录的场景）
     */
    public static LoginUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
