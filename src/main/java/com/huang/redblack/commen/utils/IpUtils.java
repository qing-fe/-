package com.huang.redblack.commen.utils;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 客户端 IP / User-Agent 获取工具
 * <p>
 * 兼容反向代理（Nginx 等）场景：优先从代理写入的请求头取真实 IP，
 * 取不到再回退到连接来源 {@link HttpServletRequest#getRemoteAddr()}。
 */
public final class IpUtils {

    private IpUtils() {
    }

    /**
     * 获取客户端真实 IP。
     * <p>
     * 优先级：X-Forwarded-For（取第一个）→ X-Real-IP → getRemoteAddr()。
     * <p>
     * 注意：X-Forwarded-For 是客户端可伪造的头，只有确认请求经过可信反向代理
     * 时才可信任。生产环境 Nginx 应使用 {@code proxy_set_header X-Forwarded-For $remote_addr;}
     * 覆盖写入，避免透传伪造值。
     */
    public static String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        // 1. X-Forwarded-For：格式 "客户端IP, 代理1, 代理2"，最左边是原始客户端
        String ip = request.getHeader("X-Forwarded-For");
        if (isValid(ip)) {
            return ip.split(",")[0].trim();
        }
        // 2. X-Real-IP：单值
        ip = request.getHeader("X-Real-IP");
        if (isValid(ip)) {
            return ip.trim();
        }
        // 3. 兜底：直连时的连接来源 IP
        return request.getRemoteAddr();
    }

    /**
     * 获取浏览器 User-Agent（可空）
     */
    public static String getUserAgent(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        return request.getHeader("User-Agent");
    }

    private static boolean isValid(String ip) {
        return ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip);
    }
}
