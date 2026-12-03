package com.huang.redblack.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 评论点赞表（唯一索引防重复点赞；取消为物理删除）
 */
@TableName(value = "review_like")
@Data
public class ReviewLike {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private BigInteger id;

    /** 评论 merchant_review.id */
    @TableField(value = "review_id")
    private BigInteger reviewId;

    /** 点赞人 users.id */
    @TableField(value = "user_id")
    private BigInteger userId;

    /** 创建时间 */
    @TableField(value = "created_at")
    private LocalDateTime createdAt;
}
