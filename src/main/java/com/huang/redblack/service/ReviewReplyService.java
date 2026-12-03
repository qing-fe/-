package com.huang.redblack.service;

import com.huang.redblack.commen.context.LoginUser;
import com.huang.redblack.pojo.dto.ReplyCreateDTO;
import com.huang.redblack.pojo.vo.ReplyVO;

import java.math.BigInteger;
import java.util.List;

/**
 * 评论回复 Service
 */
public interface ReviewReplyService {

    /**
     * 发表回复
     *
     * @return 新回复 id
     */
    BigInteger create(BigInteger reviewId, ReplyCreateDTO dto, LoginUser user);

    /**
     * 评论下的回复列表（软删除的不返回，平铺返回由前端按 parentId 组织）
     */
    List<ReplyVO> listByReview(BigInteger reviewId);
}
