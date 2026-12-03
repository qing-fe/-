package com.huang.redblack.controller;

import com.huang.redblack.commen.annotation.StudentOnly;
import com.huang.redblack.commen.context.LoginUserHolder;
import com.huang.redblack.commen.result.Result;
import com.huang.redblack.pojo.dto.ReviewUpdateDTO;
import com.huang.redblack.pojo.vo.ReviewVO;
import com.huang.redblack.service.MerchantReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigInteger;
import java.util.List;

/**
 * 我的评论接口（需学生登录）
 */
@StudentOnly
@Tag(name = "我的评论")
@RestController
@RequestMapping("/api/qing/reviews")
public class ReviewController {

    @Autowired
    private MerchantReviewService merchantReviewService;

    @Operation(summary = "我的评论（可按状态筛选，含驳回原因）")
    @GetMapping("/mine")
    public Result<List<ReviewVO>> mine(@RequestParam(required = false) Integer status) {
        return Result.success(merchantReviewService.mine(status, LoginUserHolder.require()));
    }

    @Operation(summary = "查询单条评论详情（修改前回显，仅本人）")
    @GetMapping("/{id}")
    public Result<ReviewVO> detail(@PathVariable BigInteger id) {
        return Result.success(merchantReviewService.getDetail(id, LoginUserHolder.require()));
    }

    @Operation(summary = "修改我的评论（重新进入待审核）")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable BigInteger id, @RequestBody ReviewUpdateDTO dto) {
        merchantReviewService.update(id, dto, LoginUserHolder.require());
        return Result.success("已修改，等待重新审核", null);
    }

    @Operation(summary = "删除我的评论")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable BigInteger id) {
        merchantReviewService.delete(id, LoginUserHolder.require());
        return Result.success("已删除", null);
    }
}
