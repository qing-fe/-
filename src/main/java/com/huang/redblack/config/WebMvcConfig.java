package com.huang.redblack.config;

import com.huang.redblack.commen.interceptor.AuthInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置：注册身份授权拦截器
 * <p>
 * 拦截 /api/qing/** 下除登录/刷新/文档外的全部业务路径；
 * 是否需要学生/管理员身份由 @StudentOnly / @AdminOnly 注解决定，
 * 未标注的接口只要登录即可访问。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private AuthInterceptor authInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/qing/**")
                .excludePathPatterns(
                        // 登录子路径全部放行（sendCode/register/email/password 都在 /api/qing/login/ 下）
                        "/api/qing/login/**",
                        "/api/qing/refresh",
                        "/swagger-ui/**",
                        "/v3/api-docs/**"
                );
    }
}
