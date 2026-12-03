package com.huang.redblack.pojo.vo;

import lombok.Data;

import java.math.BigInteger;
import java.util.List;

/**
 * 商家列表项 VO（概要字段，不带评论内容）
 */
@Data
public class MerchantSummaryVO {

    private BigInteger id;

    /** 商家名称 */
    private String name;

    /** 分类名称 */
    private String categoryName;

    /** 封面图 URL */
    private String coverUrl;

    /** 平均评分（0~5，一位小数；无评论时为 0） */
    private Double avgScore;

    /** 已通过评论数 */
    private Integer reviewCount;

    /** 标签名称列表 */
    private List<String> tags;
}
