package com.huang.redblack.commen.interceptor;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huang.redblack.commen.annotation.AdminOnly;
import com.huang.redblack.commen.annotation.StudentOnly;
import com.huang.redblack.commen.constant.ExceptionConstant;
import com.huang.redblack.commen.constant.MerchantConstant;
import com.huang.redblack.commen.context.LoginUser;
import com.huang.redblack.commen.context.LoginUserHolder;
import com.huang.redblack.mapper.UsersMapper;
import com.huang.redblack.pojo.entity.Users;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * 身份授权拦截器
 * <p>
 * 职责（与 RequestFilter 分工）：
 * <ul>
 *   <li>RequestFilter 只做 AT 校验，把邮箱放进 request attribute "email"；</li>
 *   <li>本拦截器按邮箱查库换取 users.id / 昵称 / 角色，构建 {@link LoginUser}，
 *       并按 {@code @StudentOnly} / {@code @AdminOnly} 注解做角色授权。</li>
 * </ul>
 * 一次请求多查一次 users 表，规模小可接受；后续可加 Redis 缓存。
 */
@Slf4j
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired
    private UsersMapper usersMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        // 静态资源等非 HandlerMethod 直接放行
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        // RequestFilter 校验通过后放入的登录邮箱
        String email = (String) request.getAttribute("email");
        if (email == null) {
            writeError(response, ExceptionConstant.UNAUTHORIZED, ExceptionConstant.MSG_TOKEN_MISSING);
            return false;
        }

        Users user = usersMapper.selectOne(new LambdaQueryWrapper<Users>()
                .eq(Users::getEmail, email)
                .last("LIMIT 1"));
        if (user == null) {
            // Token 有效但账号已不存在，按令牌失效处理
            writeError(response, ExceptionConstant.UNAUTHORIZED, ExceptionConstant.MSG_TOKEN_INVALID);
            return false;
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            writeError(response, ExceptionConstant.FORBIDDEN, MerchantConstant.MSG_ACCOUNT_DISABLED);
            return false;
        }

        // 角色授权：方法注解优先于类注解
        if (hasAnnotation(handlerMethod, StudentOnly.class)
                && (user.getRole() == null || user.getRole() != MerchantConstant.ROLE_STUDENT)) {
            writeError(response, ExceptionConstant.FORBIDDEN, ExceptionConstant.MSG_FORBIDDEN_STUDENT);
            return false;
        }
        if (hasAnnotation(handlerMethod, AdminOnly.class)
                && (user.getRole() == null || user.getRole() != MerchantConstant.ROLE_ADMIN)) {
            writeError(response, ExceptionConstant.FORBIDDEN, ExceptionConstant.MSG_FORBIDDEN_ADMIN);
            return false;
        }

        // 构建当前用户快照，供 Controller / Service 使用
        LoginUser loginUser = new LoginUser(
                user.getId(), email, user.getUsername(), user.getRole());
        request.setAttribute("loginUser", loginUser);
        LoginUserHolder.set(loginUser);
        return true;
    }

    private boolean hasAnnotation(HandlerMethod handlerMethod,
                                  Class<? extends java.lang.annotation.Annotation> type) {
        if (handlerMethod.getMethodAnnotation(type) != null) {
            return true;
        }
        return handlerMethod.getBeanType().getAnnotation(type) != null;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        LoginUserHolder.clear();
    }

    /**
     * 与 RequestFilter 保持一致的统一 JSON 错误输出
     */
    private void writeError(HttpServletResponse response, int code, String message) throws IOException {
        // 业务码推导 HTTP 状态码（401001 -> 401；401/403 直接使用）
        response.setStatus(code >= 1000 ? code / 1000 : code);
        if (code == ExceptionConstant.UNAUTHORIZED) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
        }
        response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
        String json = String.format(
                "{\"code\":%d,\"message\":\"%s\",\"data\":null,\"timestamp\":\"%s\"}",
                code, message, java.time.LocalDateTime.now().toString());
        response.getWriter().write(json);
    }
}
