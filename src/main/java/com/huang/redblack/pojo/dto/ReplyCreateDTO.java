package com.huang.redblack.pojo.dto;

import lombok.Data;

import java.math.BigInteger;

/**
 * 发表回复入参
 */
@Data
public class ReplyCreateDTO {

    /** 回复哪条回复 review_reply.id；null=直接回复评论 */
    private BigInteger parentId;

    /** 回复给谁 users.id（展示 @xxx），直接回复评论时可空 */
    private BigInteger replyToUserId;

    /** 回复内容（1~500 字） */
    private String content;
}
