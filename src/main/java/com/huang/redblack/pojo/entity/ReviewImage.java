package com.huang.redblack.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 评论图片表（一期图片 URL 由前端直传，文件上传二期接入 FileStorage）
 */
@TableName(value = "review_image")
@Data
public class ReviewImage {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private BigInteger id;

    /** 评论 merchant_review.id */
    @TableField(value = "review_id")
    private BigInteger reviewId;

    /** 图片 URL */
    @TableField(value = "url")
    private String url;

    /** 展示顺序 */
    @TableField(value = "sort_order")
    private Integer sortOrder;

    @TableField(value = "created_at")
    private LocalDateTime createdAt;
}
