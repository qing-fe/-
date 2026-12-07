package com.huang.redblack.commen.log;

import com.huang.redblack.commen.constant.UserAuthLogsConstant;
import com.huang.redblack.commen.utils.IpUtils;
import com.huang.redblack.mapper.UserAuthLogsMapper;
import com.huang.redblack.pojo.entity.UserAuthLogs;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 认证日志记录组件
 * <p>
 * 统一封装 user_auth_logs 的写入，自动补全 ip / user_agent / created_at，
 * 消除各认证方法中「手动 new + set + insert」的重复代码。
 */
@Component
public class AuthLogHelper {

    @Autowired
    private UserAuthLogsMapper userAuthLogsMapper;

    /** 记录成功日志 */
    public void success(String email, BigInteger userId, String operation) {
        insert(email, userId, operation, UserAuthLogsConstant.SUCCESS, null);
    }

    /** 记录失败日志 */
    public void fail(String email, String operation, String reason) {
        insert(email, null, operation, UserAuthLogsConstant.FAIL, reason);
    }

    private void insert(String email, BigInteger userId, String operation,
                        Integer result, String failReason) {
        UserAuthLogs log = new UserAuthLogs();
        log.setEmail(email);
        log.setUser_id(userId);
        log.setOperation(operation);
        log.setResult(result);
        log.setFail_reason(failReason);

        HttpServletRequest request = currentRequest();
        log.setIp(IpUtils.getClientIp(request));
        log.setUser_agent(IpUtils.getUserAgent(request));
        log.setCreated_at(LocalDateTime.now());

        userAuthLogsMapper.insert(log);
    }

    /** 从 Spring 上下文取当前请求（非 Web 场景返回 null） */
    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }
}
