package com.huang.redblack.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.huang.redblack.mapper.CategoryMapper;
import com.huang.redblack.pojo.entity.Category;
import com.huang.redblack.pojo.vo.CategoryVO;
import com.huang.redblack.service.CategoryService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商家分类 Service 实现
 */
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Override
    public List<CategoryVO> listEnabled() {
        List<Category> categories = lambdaQuery()
                .eq(Category::getStatus, 1)
                .orderByAsc(Category::getSortOrder)
                .orderByAsc(Category::getId)
                .list();
        return categories.stream().map(c -> {
            CategoryVO vo = new CategoryVO();
            vo.setId(c.getId());
            vo.setName(c.getName());
            vo.setSortOrder(c.getSortOrder());
            return vo;
        }).toList();
    }
}
