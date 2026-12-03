package com.huang.redblack.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.huang.redblack.mapper.TagMapper;
import com.huang.redblack.pojo.entity.Tag;
import com.huang.redblack.pojo.vo.TagVO;
import com.huang.redblack.service.TagService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商家标签 Service 实现
 */
@Service
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    @Override
    public List<TagVO> listAll() {
        List<Tag> tags = lambdaQuery().orderByAsc(Tag::getId).list();
        return tags.stream().map(t -> {
            TagVO vo = new TagVO();
            vo.setId(t.getId());
            vo.setName(t.getName());
            return vo;
        }).toList();
    }
}
