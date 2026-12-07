package com.huang.redblack.pojo.vo;

import com.huang.redblack.commen.result.PageVO;
import lombok.Data;

import java.util.List;

/**
 * 商家评论页 VO：已通过评论的分页 + 当前用户自己的未通过评论回显
 */
@Data
public class MerchantReviewListVO {

    /** 已通过评论分页 */
    private PageVO<ReviewVO> page;

    /** 当前用户在该商家下的待审核/已驳回/已隐藏评论 */
    private List<ReviewVO> myReviews;
}
