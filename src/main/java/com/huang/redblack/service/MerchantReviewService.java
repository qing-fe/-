package com.huang.redblack.service;

import com.huang.redblack.commen.context.LoginUser;
import com.huang.redblack.commen.result.PageVO;
import com.huang.redblack.pojo.dto.ReviewCreateDTO;
import com.huang.redblack.pojo.dto.ReviewUpdateDTO;
import com.huang.redblack.pojo.vo.BatchActionResultVO;
import com.huang.redblack.pojo.vo.MerchantReviewListVO;
import com.huang.redblack.pojo.vo.ReviewVO;

import java.math.BigInteger;
import java.util.List;

/**
 * 商家评论 Service（学生侧 + 管理员侧）
 */
public interface MerchantReviewService {

    /**
     * 商家下已通过评论游标分页 + 当前用户自己的未通过评论
     */
    MerchantReviewListVO listByMerchant(BigInteger merchantId, String cursor, Integer pageSize, LoginUser user);

    /**
     * 发表评论（一人一商家一条；进入待审核）
     *
     * @return 新评论 id
     */
    BigInteger create(BigInteger merchantId, ReviewCreateDTO dto, LoginUser user);

    /**
     * 查询单条评论详情（修改评论前回显用，仅本人可查）
     */
    ReviewVO getDetail(BigInteger reviewId, LoginUser user);

    /**
     * 修改自己的评论（重新进入待审核，旧分值从统计中扣除，并清空点赞、软删回复）
     */
    void update(BigInteger reviewId, ReviewUpdateDTO dto, LoginUser user);

    /**
     * 删除自己的评论（物理删除；曾通过的同步扣减统计）
     */
    void delete(BigInteger reviewId, LoginUser user);

    /**
     * 我的评论（可按状态筛选，含驳回原因）
     */
    List<ReviewVO> mine(Integer status, LoginUser user);

    /**
     * 指定用户在指定商家下的全部评论（商家详情页“我的评论”回显用）
     */
    List<ReviewVO> listMineByMerchant(BigInteger merchantId, BigInteger userId);

    // ==================== 管理员 ====================

    /**
     * 管理员评论列表（可按 status 过滤，游标分页）
     */
    PageVO<ReviewVO> adminPage(Integer status, String cursor, Integer pageSize);

    /**
     * 通过评论（CAS：仅待审核可操作；同事务累加商家统计）
     */
    void approve(BigInteger id, LoginUser admin);

    /**
     * 驳回评论（CAS：仅待审核可操作，附原因）
     */
    void reject(BigInteger id, String reason, LoginUser admin);

    /**
     * 隐藏评论（CAS：仅已通过可操作；同事务扣减商家统计）
     */
    void hide(BigInteger id, LoginUser admin);

    // ==================== 批量审核 ====================

    /**
     * 批量通过评论（部分成功：逐条 CAS，成功记录累加商家统计）
     */
    BatchActionResultVO approveBatch(List<BigInteger> ids, LoginUser admin);

    /**
     * 批量驳回评论（部分成功：逐条 CAS）
     */
    BatchActionResultVO rejectBatch(List<BigInteger> ids, String reason, LoginUser admin);

    /**
     * 批量隐藏评论（部分成功：逐条 CAS，成功记录扣减商家统计）
     */
    BatchActionResultVO hideBatch(List<BigInteger> ids, LoginUser admin);
}
