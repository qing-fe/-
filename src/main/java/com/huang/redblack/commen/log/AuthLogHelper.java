package com.huang.redblack.commen.log;

import com.huang.redblack.commen.constant.UserAuthLogsConstant;
import com.huang.redblack.commen.utils.IpUtils;
import com.huang.redblack.mapper.UserAuthLogsMapper;
import com.huang.redblack.pojo.entity.UserAuthLogs;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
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
 * <p>
 * 两条防护（2026-12-07 SQL 审查）：
 * <ul>
 *   <li>超长截断：fail_reason 存的是原始异常 message（非业务异常可能极长）、
 *       user_agent 来自可任意长的 HTTP 头，超列宽会让 insert 失败；</li>
 *   <li>异常不外溢：fail() 通常在 catch 块中调用，若 insert 自身抛出
 *       会替换掉真实业务异常，把本该返回的 400/401 变成 500。
 *       日志写入失败只记 warn，不影响业务响应。</li>
 * </ul>
 */
@Slf4j
@Component
public class AuthLogHelper {

    /** fail_reason 截断长度（对齐业务惯例 200；若 DDL 列宽不同请同步调整） */
    private static final int FAIL_REASON_MAX = 200;
    /** user_agent 截断长度（HTTP 头可任意长） */
    private static final int USER_AGENT_MAX = 255;
    /** ip 截断长度 */
    private static final int IP_MAX = 64;

    @Autowired
    private UserAuthLogsMapper userAuthLogsMapper;

    /** 记录成功日志（写入失败不外溢，不影响业务响应） */
    public void success(String email, BigInteger userId, String operation) {
        try {
            insert(email, userId, operation, UserAuthLogsConstant.SUCCESS, null);
        } catch (Exception e) {
            log.warn("认证日志写入失败 | email={} | operation={}", email, operation, e);
        }
    }

    /** 记录失败日志（写入失败不外溢，避免吞掉真实业务异常） */
    public void fail(String email, String operation, String reason) {
        try {
            insert(email, null, operation, UserAuthLogsConstant.FAIL,
                    truncate(reason, FAIL_REASON_MAX));
        } catch (Exception e) {
            log.warn("认证日志写入失败 | email={} | operation={}", email, operation, e);
        }
    }

    private void insert(String email, BigInteger userId, String operation,
                        Integer result, String failReason) {
        UserAuthLogs authLog = new UserAuthLogs();
        authLog.setEmail(email);
        authLog.setUser_id(userId);
        authLog.setOperation(operation);
        authLog.setResult(result);
        authLog.setFail_reason(failReason);

        HttpServletRequest request = currentRequest();
        authLog.setIp(truncate(IpUtils.getClientIp(request), IP_MAX));
        authLog.setUser_agent(truncate(IpUtils.getUserAgent(request), USER_AGENT_MAX));
        authLog.setCreated_at(LocalDateTime.now());

        userAuthLogsMapper.insert(authLog);
    }

    /** 截断到指定长度，null 原样返回 */
    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    /** 从 Spring 上下文取当前请求（非 Web 场景返回 null） */
    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }
}
