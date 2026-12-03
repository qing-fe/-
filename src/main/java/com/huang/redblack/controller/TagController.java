package com.huang.redblack.controller;

import com.huang.redblack.commen.annotation.StudentOnly;
import com.huang.redblack.commen.result.Result;
import com.huang.redblack.pojo.vo.TagVO;
import com.huang.redblack.service.TagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商家标签接口（需学生登录）
 */
@StudentOnly
@Tag(name = "标签")
@RestController
@RequestMapping("/api/qing/tags")
public class TagController {

    @Autowired
    private TagService tagService;

    @Operation(summary = "标签列表")
    @GetMapping
    public Result<List<TagVO>> list() {
        return Result.success(tagService.listAll());
    }
}
