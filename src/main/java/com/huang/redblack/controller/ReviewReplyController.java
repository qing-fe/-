package com.huang.redblack.controller;

import com.huang.redblack.commen.annotation.StudentOnly;
import com.huang.redblack.commen.context.LoginUserHolder;
import com.huang.redblack.commen.result.Result;
import com.huang.redblack.pojo.dto.ReplyCreateDTO;
import com.huang.redblack.pojo.vo.ReplyVO;
import com.huang.redblack.service.ReviewReplyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigInteger;
import java.util.List;

/**
 * 评论回复接口（需学生登录；回复不审核）
 */
@StudentOnly
@Tag(name = "评论回复")
@RestController
@RequestMapping("/api/qing/reviews/{reviewId}/replies")
public class ReviewReplyController {

    @Autowired
    private ReviewReplyService reviewReplyService;

    @Operation(summary = "发表回复")
    @PostMapping
    public Result<BigInteger> create(@PathVariable BigInteger reviewId,
                                     @RequestBody ReplyCreateDTO dto) {
        return Result.success("已回复", reviewReplyService.create(reviewId, dto, LoginUserHolder.require()));
    }

    @Operation(summary = "回复列表")
    @GetMapping
    public Result<List<ReplyVO>> list(@PathVariable BigInteger reviewId) {
        return Result.success(reviewReplyService.listByReview(reviewId));
    }
}
