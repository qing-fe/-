package com.huang.redblack.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 商家评论表
 * <p>
 * 一人一商家一条（uk_review_merchant_user 唯一索引兜底并发）；
 * 用户删除为物理删除，管理员下架用 HIDDEN 状态。
 */
@TableName(value = "merchant_review")
@Data
public class MerchantReview {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private BigInteger id;

    /** 商家 merchant.id */
    @TableField(value = "merchant_id")
    private BigInteger merchantId;

    /** 评论人 users.id */
    @TableField(value = "user_id")
    private BigInteger userId;

    /** 半星评分：1=0.5星 … 10=5星（避免浮点误差，接口层再除以 2） */
    @TableField(value = "score_half")
    private Integer scoreHalf;

    /** 评论内容（1~500 字） */
    @TableField(value = "content")
    private String content;

    /** 点赞数（冗余，随点赞/取消原子增减） */
    @TableField(value = "like_count")
    private Integer likeCount;

    /** 状态：0-待审核 1-已通过 2-已驳回 3-已隐藏 */
    @TableField(value = "status")
    private Integer status;

    /** 驳回原因（用户可见） */
    @TableField(value = "reject_reason")
    private String rejectReason;

    /** 审核人 users.id */
    @TableField(value = "reviewed_by")
    private BigInteger reviewedBy;

    /** 审核时间 */
    @TableField(value = "reviewed_at")
    private LocalDateTime reviewedAt;

    /** 乐观锁版本号 */
    @Version
    @TableField(value = "version")
    private Integer version;

    @TableField(value = "created_at")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at")
    private LocalDateTime updatedAt;
}
