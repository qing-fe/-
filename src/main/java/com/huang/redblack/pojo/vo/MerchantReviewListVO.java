package com.huang.redblack.pojo.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.huang.redblack.commen.result.PageVO;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 商家评论页 VO：继承 {@link PageVO} 与其它列表接口同构（扁平结构），
 * 额外携带当前用户自己的未通过评论回显。
 * <p>
 * 响应字段 list / pageSize / hasNext / nextCursor 平铺在顶层；
 * myReviews 仅首页（不带 cursor 请求）返回，翻页时省略。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
public class MerchantReviewListVO extends PageVO<ReviewVO> {

    /** 当前用户在该商家下的待审核/已驳回/已隐藏评论（仅首页返回） */
    private List<ReviewVO> myReviews;
}
