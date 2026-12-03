package com.huang.redblack.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 评论回复表（挂载在评论下，支持楼中楼；无唯一索引，支持软删除）
 */
@TableName(value = "review_reply")
@Data
public class ReviewReply {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private BigInteger id;

    /** 挂在哪条评论下 merchant_review.id */
    @TableField(value = "review_id")
    private BigInteger reviewId;

    /** 回复哪条回复 review_reply.id；NULL=直接回复评论 */
    @TableField(value = "parent_id")
    private BigInteger parentId;

    /** 回复人 users.id */
    @TableField(value = "user_id")
    private BigInteger userId;

    /** 回复给谁 users.id（展示 @xxx） */
    @TableField(value = "reply_to_user_id")
    private BigInteger replyToUserId;

    /** 回复内容 */
    @TableField(value = "content")
    private String content;

    /** 软删除时间（NULL 表示未删除） */
    @TableField(value = "deleted_at")
    private LocalDateTime deletedAt;

    /** 创建时间 */
    @TableField(value = "created_at")
    private LocalDateTime createdAt;
}
