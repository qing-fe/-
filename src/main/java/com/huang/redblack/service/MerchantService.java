package com.huang.redblack.service;

import com.huang.redblack.commen.context.LoginUser;
import com.huang.redblack.commen.result.PageVO;
import com.huang.redblack.pojo.dto.MerchantQueryDTO;
import com.huang.redblack.pojo.dto.MerchantSubmitDTO;
import com.huang.redblack.pojo.vo.MerchantDetailVO;
import com.huang.redblack.pojo.vo.MerchantSummaryVO;
import com.huang.redblack.pojo.vo.MyMerchantVO;

import java.math.BigInteger;
import java.util.List;

/**
 * 商家 Service（学生侧 + 管理员侧）
 */
public interface MerchantService {

    /**
     * 商家分页列表（仅已上架）
     */
    PageVO<MerchantSummaryVO> page(MerchantQueryDTO query);

    /**
     * 商家详情（仅已上架；附带当前用户自己的评论）
     */
    MerchantDetailVO detail(BigInteger id, LoginUser user);

    /**
     * 学生提交商家（进入待审核）
     *
     * @return 新商家 id
     */
    BigInteger submit(MerchantSubmitDTO dto, LoginUser user);

    /**
     * 我提交的商家（含审核状态与驳回原因）
     */
    List<MyMerchantVO> mine(LoginUser user);

    // ==================== 管理员 ====================

    /**
     * 管理员直建商家（直接上架）
     *
     * @return 新商家 id
     */
    BigInteger adminCreate(MerchantSubmitDTO dto, LoginUser admin);

    /**
     * 管理员商家列表（可按 status 过滤）
     */
    PageVO<MerchantSummaryVO> adminPage(MerchantQueryDTO query);

    /**
     * 通过商家（CAS：仅待审核可操作）
     */
    void approve(BigInteger id, LoginUser admin);

    /**
     * 驳回商家（CAS：仅待审核可操作，附原因）
     */
    void reject(BigInteger id, String reason, LoginUser admin);

    /**
     * 下架商家（CAS：仅已上架可操作）
     */
    void offline(BigInteger id, LoginUser admin);
}
