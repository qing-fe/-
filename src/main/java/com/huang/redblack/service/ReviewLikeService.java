package com.huang.redblack.service;

import com.huang.redblack.commen.context.LoginUser;

import java.math.BigInteger;

/**
 * 评论点赞 Service
 */
public interface ReviewLikeService {

    /** 点赞（幂等：重复点赞不报错） */
    void like(BigInteger reviewId, LoginUser user);

    /** 取消点赞 */
    void unlike(BigInteger reviewId, LoginUser user);
}
