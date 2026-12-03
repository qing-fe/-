package com.huang.redblack.controller;

import com.huang.redblack.commen.annotation.StudentOnly;
import com.huang.redblack.commen.context.LoginUserHolder;
import com.huang.redblack.commen.result.PageVO;
import com.huang.redblack.commen.result.Result;
import com.huang.redblack.pojo.dto.MerchantQueryDTO;
import com.huang.redblack.pojo.dto.MerchantSubmitDTO;
import com.huang.redblack.pojo.vo.MerchantDetailVO;
import com.huang.redblack.pojo.vo.MerchantSummaryVO;
import com.huang.redblack.pojo.vo.MyMerchantVO;
import com.huang.redblack.service.MerchantService;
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
 * 商家接口（学生侧，需学生登录）
 */
@StudentOnly
@Tag(name = "商家")
@RestController
@RequestMapping("/api/qing/merchants")
public class MerchantController {

    @Autowired
    private MerchantService merchantService;

    @Operation(summary = "商家列表（分页 + 筛选 + 排序）")
    @GetMapping
    public Result<PageVO<MerchantSummaryVO>> page(MerchantQueryDTO query) {
        return Result.success(merchantService.page(query));
    }

    @Operation(summary = "商家详情（附带我在该商家下的评论）")
    @GetMapping("/{id}")
    public Result<MerchantDetailVO> detail(@PathVariable BigInteger id) {
        return Result.success(merchantService.detail(id, LoginUserHolder.require()));
    }

    @Operation(summary = "提交新商家（进入待审核）")
    @PostMapping
    public Result<BigInteger> submit(@RequestBody MerchantSubmitDTO dto) {
        return Result.success("已提交，等待审核", merchantService.submit(dto, LoginUserHolder.require()));
    }

    @Operation(summary = "我提交的商家（含审核状态）")
    @GetMapping("/mine")
    public Result<List<MyMerchantVO>> mine() {
        return Result.success(merchantService.mine(LoginUserHolder.require()));
    }
}
