package com.huang.redblack.commen.constant;

/**
 * 验证码使用场景常量
 * <p>
 * 验证码必须与场景绑定，防止注册验证码被拿去登录、登录验证码被拿去注册。
 * Redis Key 格式：user:{email}:verify-code:{scene}
 */
public class VerifyCodeSceneConstant {

    public static final String REGISTER = "register";
    public static final String LOGIN = "login";

    private VerifyCodeSceneConstant() {
    }
}
