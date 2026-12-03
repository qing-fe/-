package com.huang.redblack.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO {
    private String username;
    private String password;
    private String email;
    private String verifyCode; // 验证码
    private String scene; // 验证码场景：register（注册）/ login（登录）
    private String avatarUrl; // 头像地址
}
