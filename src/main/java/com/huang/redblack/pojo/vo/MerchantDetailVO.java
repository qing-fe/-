package com.huang.redblack.pojo.vo;

import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商家详情 VO
 */
@Data
public class MerchantDetailVO {

    private BigInteger id;

    private String name;

    private String categoryName;

    private String address;

    private String coverUrl;

    private String description;

    /** 平均评分（0~5，一位小数；无评论时为 0） */
    private Double avgScore;

    private Integer reviewCount;

    /** 标签名称列表 */
    private List<String> tags;

    private LocalDateTime createdAt;

    /** 当前用户在该商家下的全部评论（含待审/驳回，便于“我的评论”回显） */
    private List<ReviewVO> myReviews;
}
