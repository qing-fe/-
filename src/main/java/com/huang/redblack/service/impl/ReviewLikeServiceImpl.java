package com.huang.redblack.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.huang.redblack.commen.constant.ExceptionConstant;
import com.huang.redblack.commen.constant.MerchantConstant;
import com.huang.redblack.commen.context.LoginUser;
import com.huang.redblack.commen.exception.BusinessException;
import com.huang.redblack.mapper.MerchantReviewMapper;
import com.huang.redblack.mapper.ReviewLikeMapper;
import com.huang.redblack.pojo.entity.MerchantReview;
import com.huang.redblack.pojo.entity.ReviewLike;
import com.huang.redblack.service.ReviewLikeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 评论点赞 Service 实现
 * <p>
 * 点赞为物理插入，靠唯一索引 uk_like_review_user 幂等；
 * 取消为物理删除（软删会占死唯一索引，导致无法重新点赞）。
 */
@Service
public class ReviewLikeServiceImpl implements ReviewLikeService {

    @Autowired
    private ReviewLikeMapper reviewLikeMapper;

    @Autowired
    private MerchantReviewMapper merchantReviewMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void like(BigInteger reviewId, LoginUser user) {
        requireApproved(reviewId);
        try {
            ReviewLike like = new ReviewLike();
            like.setReviewId(reviewId);
            like.setUserId(user.getId());
            like.setCreatedAt(LocalDateTime.now());
            reviewLikeMapper.insert(like);
        } catch (DuplicateKeyException e) {
            // 已点过赞，幂等处理
            return;
        }
        incrLikeCount(reviewId, 1);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unlike(BigInteger reviewId, LoginUser user) {
        requireApproved(reviewId);
        int rows = reviewLikeMapper.delete(new LambdaQueryWrapper<ReviewLike>()
                .eq(ReviewLike::getReviewId, reviewId)
                .eq(ReviewLike::getUserId, user.getId()));
        if (rows > 0) {
            incrLikeCount(reviewId, -1);
        }
    }

    /** 评论必须存在且已通过，才允许点赞/取消 */
    private MerchantReview requireApproved(BigInteger reviewId) {
        MerchantReview review = merchantReviewMapper.selectById(reviewId);
        if (review == null || !Objects.equals(review.getStatus(), MerchantConstant.REVIEW_APPROVED)) {
            throw new BusinessException(ExceptionConstant.NOT_FOUND, MerchantConstant.MSG_REVIEW_NOT_FOUND);
        }
        return review;
    }

    /** 原子增减点赞数（一条 SQL 完成读改写，避免并发覆盖） */
    private void incrLikeCount(BigInteger reviewId, int delta) {
        merchantReviewMapper.update(null, new UpdateWrapper<MerchantReview>()
                .eq("id", reviewId)
                .setSql("like_count = like_count + " + delta));
    }
}
