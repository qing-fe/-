package com.huang.redblack.commen.utils;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * 游标分页工具类
 * <p>
 * 游标格式：Base64Url(sortField,sortOrder,fingerprint,字段1值,...,id值)
 * <p>
 * 排序字段里必须包含唯一列（如 id）作为 tie-breaker，
 * 否则相同排序值的数据会出现游标歧义。
 * <p>
 * 游标绑定排序参数（sortField + sortOrder）和请求上下文指纹（fingerprint），
 * 防止客户端切换排序、筛选条件或商家后，用旧游标请求导致数据错乱或跳过。
 * 非法游标一律抛出 {@link IllegalArgumentException}，由调用方转为 400。
 * <p>
 * 时间值使用不带时区的 LocalDateTime 字符串：游标只在生成它的同一服务端解析，
 * 数据库连接固定 serverTimezone（见 application.yaml 的 JDBC URL），因此不依赖
 * 游标自身的时区信息；若变更 JDBC 时区配置，需清空在途游标（格式校验会自然拦截旧游标）。
 */
public final class CursorUtils {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private CursorUtils() {
    }

    /**
     * 编码游标：排序字段、排序方向、上下文指纹、以及多个字段值按逗号拼接后 Base64Url 编码。
     *
     * @param sortField   排序字段（前端语义，如 avgScore / createdAt）
     * @param sortOrder   排序方向（asc / desc）
     * @param fingerprint 请求上下文指纹（筛选参数/商家 id 的哈希，防止跨上下文复用游标）
     * @param values      排序字段值（最后一个是 id）
     */
    public static String encode(String sortField, String sortOrder, String fingerprint, Object... values) {
        StringBuilder sb = new StringBuilder();
        sb.append(sortField).append(',').append(sortOrder).append(',').append(fingerprint);
        for (Object v : values) {
            sb.append(',').append(v);
        }
        return ENCODER.encodeToString(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 解码游标，返回字符串数组 [sortField, sortOrder, fingerprint, value1, ..., id]。
     * <p>
     * 解析失败（格式错误、Base64 非法、字段不足）一律抛出
     * {@link IllegalArgumentException}，不再静默降级为第一页。
     *
     * @throws IllegalArgumentException 游标为空或格式非法
     */
    public static String[] decode(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            throw new IllegalArgumentException("游标不能为空");
        }
        try {
            String raw = new String(DECODER.decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split(",");
            // sortField, sortOrder, fingerprint, 至少一个排序值, id → 最少 5 段
            if (parts.length < 5) {
                throw new IllegalArgumentException("游标格式错误");
            }
            return parts;
        } catch (IllegalArgumentException e) {
            throw e; // 直接透传我们自己抛的异常
        } catch (Exception e) {
            throw new IllegalArgumentException("非法游标格式");
        }
    }

    /**
     * 快捷构造 created_at + id 双字段游标（固定排序 createdAt DESC）
     *
     * @param fingerprint 请求上下文指纹（学生列表为商家维度，管理员列表为状态筛选）
     */
    public static String ofCreatedAtId(LocalDateTime createdAt, BigInteger id, String fingerprint) {
        return encode("createdAt", "desc", fingerprint, createdAt.toString(), id.toString());
    }

    /**
     * 请求上下文指纹：对调用方拼接的上下文串（筛选参数、商家 id 等）取 SHA-256 前 8 字节 hex。
     * <p>
     * 指纹进游标而非明文：一是控制游标体积，二是避免筛选值里的逗号破坏游标解析。
     */
    public static String fingerprint(String context) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(context.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            // JDK 规范保证 SHA-256 可用，此处仅为满足编译器检查
            throw new IllegalStateException("SHA-256 digest 不可用", e);
        }
    }
}
