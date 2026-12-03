package com.huang.redblack.pojo.dto;

import lombok.Data;

import java.util.List;

/**
 * 修改评论入参（修改后重新进入待审核，旧分值从统计中扣除）
 */
@Data
public class ReviewUpdateDTO {

    /** 评分：0.5 ~ 5，0.5 的整数倍 */
    private Double score;

    /** 评论内容（1~500 字） */
    private String content;

    /** 评论图片 URL 列表（≤3 张，整体替换） */
    private List<String> imageUrls;
}
