package com.huang.redblack.pojo.vo;

import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 评论回复 VO（楼中楼平铺返回，前端按 parentId 组织）
 */
@Data
public class ReplyVO {

    private BigInteger id;

    private BigInteger reviewId;

    /** 回复哪条回复；null=直接回复评论 */
    private BigInteger parentId;

    /** 回复人 */
    private BigInteger userId;

    /** 回复人昵称 */
    private String nickname;

    /** 被回复人 */
    private BigInteger replyToUserId;

    /** 被回复人昵称 */
    private String replyToNickname;

    /** 回复内容 */
    private String content;

    private LocalDateTime createdAt;
}
