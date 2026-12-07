package com.huang.redblack.pojo.vo;

import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论 VO（展示昵称，其余匿名；自己的评论带审核状态与驳回原因）
 */
@Data
public class ReviewVO {

    private BigInteger id;

    private BigInteger merchantId;

    /** 商家名称（“我的评论”页展示用） */
    private String merchantName;

    /** 评论人昵称 */
    private String nickname;

    /** 评分（0.5 ~ 5，由 score_half / 2 换算） */
    private Double score;

    private String content;

    /** 点赞数 */
    private Integer likeCount;

    /** 当前用户是否已赞（未登录/管理员审核场景为 null） */
    private Boolean liked;

    /** 图片 URL 列表 */
    private List<String> imageUrls;

    /** 状态：0-待审核 1-已通过 2-已驳回 3-已隐藏（仅本人/管理员可见） */
    private Integer status;

    /** 驳回原因（仅本人可见） */
    private String rejectReason;

    private LocalDateTime createdAt;
}
