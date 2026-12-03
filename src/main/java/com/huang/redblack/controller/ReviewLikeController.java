package com.huang.redblack.controller;

import com.huang.redblack.commen.annotation.StudentOnly;
import com.huang.redblack.commen.context.LoginUserHolder;
import com.huang.redblack.commen.result.Result;
import com.huang.redblack.service.ReviewLikeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigInteger;

/**
 * 评论点赞接口（需学生登录）
 */
@StudentOnly
@Tag(name = "评论点赞")
@RestController
@RequestMapping("/api/qing/reviews/{reviewId}/like")
public class ReviewLikeController {

    @Autowired
    private ReviewLikeService reviewLikeService;

    @Operation(summary = "点赞评论")
    @PostMapping
    public Result<Void> like(@PathVariable BigInteger reviewId) {
        reviewLikeService.like(reviewId, LoginUserHolder.require());
        return Result.success("已点赞", null);
    }

    @Operation(summary = "取消点赞")
    @DeleteMapping
    public Result<Void> unlike(@PathVariable BigInteger reviewId) {
        reviewLikeService.unlike(reviewId, LoginUserHolder.require());
        return Result.success("已取消点赞", null);
    }
}
