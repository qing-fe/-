package com.huang.redblack.controller;

import com.huang.redblack.commen.annotation.StudentOnly;
import com.huang.redblack.commen.context.LoginUserHolder;
import com.huang.redblack.commen.result.Result;
import com.huang.redblack.pojo.dto.ReviewCreateDTO;
import com.huang.redblack.pojo.vo.MerchantReviewListVO;
import com.huang.redblack.service.MerchantReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigInteger;

/**
 * 商家评论接口（挂在商家子路径下，需学生登录）
 */
@StudentOnly
@Tag(name = "商家评论")
@RestController
@RequestMapping("/api/qing/merchants/{merchantId}/reviews")
public class MerchantReviewController {

    @Autowired
    private MerchantReviewService merchantReviewService;

    @Operation(summary = "商家评论列表（已通过分页 + 我的未通过回显）")
    @GetMapping
    public Result<MerchantReviewListVO> list(@PathVariable BigInteger merchantId,
                                             @RequestParam(required = false) Integer pageNum,
                                             @RequestParam(required = false) Integer pageSize) {
        return Result.success(merchantReviewService.listByMerchant(
                merchantId, pageNum, pageSize, LoginUserHolder.require()));
    }

    @Operation(summary = "发表评论（一人一商家一条，进入待审核）")
    @PostMapping
    public Result<BigInteger> create(@PathVariable BigInteger merchantId,
                                     @RequestBody ReviewCreateDTO dto) {
        return Result.success("已提交，等待审核",
                merchantReviewService.create(merchantId, dto, LoginUserHolder.require()));
    }
}
