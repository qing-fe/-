package com.huang.redblack.commen.context;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigInteger;

/**
 * 当前登录用户快照
 * <p>
 * 由 {@code AuthInterceptor} 在每次请求校验通过后构建，
 * 存入 request attribute "loginUser" 与 {@link LoginUserHolder}。
 */
@Data
@AllArgsConstructor
public class LoginUser {

    /** users.id */
    private BigInteger id;

    /** 登录邮箱（JWT subject） */
    private String email;

    /** 昵称（展示用） */
    private String username;

    /** 角色：1-学生 100-管理员 */
    private Integer role;

    public boolean isAdmin() {
        return role != null && role == 100;
    }
}
