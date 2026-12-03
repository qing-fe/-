package com.huang.redblack.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huang.redblack.commen.constant.ExceptionConstant;
import com.huang.redblack.commen.constant.MerchantConstant;
import com.huang.redblack.commen.context.LoginUser;
import com.huang.redblack.commen.exception.BusinessException;
import com.huang.redblack.mapper.MerchantReviewMapper;
import com.huang.redblack.mapper.ReviewReplyMapper;
import com.huang.redblack.mapper.UsersMapper;
import com.huang.redblack.pojo.dto.ReplyCreateDTO;
import com.huang.redblack.pojo.entity.MerchantReview;
import com.huang.redblack.pojo.entity.ReviewReply;
import com.huang.redblack.pojo.entity.Users;
import com.huang.redblack.pojo.vo.ReplyVO;
import com.huang.redblack.service.ReviewReplyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 评论回复 Service 实现
 * <p>
 * 回复不审核，直接可见；挂载的评论必须已通过。
 * 删除用软删除（deleted_at），因为回复表无唯一索引，软删不会与约束冲突。
 */
@Service
public class ReviewReplyServiceImpl implements ReviewReplyService {

    @Autowired
    private ReviewReplyMapper reviewReplyMapper;

    @Autowired
    private MerchantReviewMapper merchantReviewMapper;

    @Autowired
    private UsersMapper usersMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigInteger create(BigInteger reviewId, ReplyCreateDTO dto, LoginUser user) {
        requireApproved(reviewId);
        String content = validateContent(dto.getContent());

        ReviewReply reply = new ReviewReply();
        reply.setReviewId(reviewId);
        reply.setParentId(dto.getParentId());
        reply.setUserId(user.getId());
        reply.setReplyToUserId(dto.getReplyToUserId());
        reply.setContent(content);
        reply.setCreatedAt(LocalDateTime.now());
        reviewReplyMapper.insert(reply);
        return reply.getId();
    }

    @Override
    public List<ReplyVO> listByReview(BigInteger reviewId) {
        requireApproved(reviewId);
        List<ReviewReply> replies = reviewReplyMapper.selectList(new LambdaQueryWrapper<ReviewReply>()
                .eq(ReviewReply::getReviewId, reviewId)
                .isNull(ReviewReply::getDeletedAt)
                .orderByAsc(ReviewReply::getCreatedAt)
                .orderByAsc(ReviewReply::getId));
        return toReplyVOs(replies);
    }

    /** 评论必须存在且已通过，才允许回复/查看回复 */
    private MerchantReview requireApproved(BigInteger reviewId) {
        MerchantReview review = merchantReviewMapper.selectById(reviewId);
        if (review == null || !Objects.equals(review.getStatus(), MerchantConstant.REVIEW_APPROVED)) {
            throw new BusinessException(ExceptionConstant.NOT_FOUND, MerchantConstant.MSG_REVIEW_NOT_FOUND);
        }
        return review;
    }

    private String validateContent(String content) {
        if (content == null) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, MerchantConstant.MSG_CONTENT_INVALID);
        }
        String trimmed = content.trim();
        if (trimmed.isEmpty() || trimmed.length() > MerchantConstant.CONTENT_MAX) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, MerchantConstant.MSG_CONTENT_INVALID);
        }
        return trimmed;
    }

    /** 回复转 VO：批量查昵称，避免 N+1 */
    private List<ReplyVO> toReplyVOs(List<ReviewReply> replies) {
        if (replies == null || replies.isEmpty()) {
            return List.of();
        }
        Set<BigInteger> userIds = new HashSet<>();
        for (ReviewReply r : replies) {
            if (r.getUserId() != null) {
                userIds.add(r.getUserId());
            }
            if (r.getReplyToUserId() != null) {
                userIds.add(r.getReplyToUserId());
            }
        }
        Map<BigInteger, String> nicknameMap = userIds.isEmpty() ? Map.of()
                : usersMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(Users::getId,
                                u -> u.getUsername() == null ? "" : u.getUsername()));

        return replies.stream().map(r -> {
            ReplyVO vo = new ReplyVO();
            vo.setId(r.getId());
            vo.setReviewId(r.getReviewId());
            vo.setParentId(r.getParentId());
            vo.setUserId(r.getUserId());
            vo.setNickname(nicknameMap.getOrDefault(r.getUserId(), ""));
            vo.setReplyToUserId(r.getReplyToUserId());
            vo.setReplyToNickname(nicknameMap.getOrDefault(r.getReplyToUserId(), ""));
            vo.setContent(r.getContent());
            vo.setCreatedAt(r.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
    }
}
