package com.huang.redblack.commen.result;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

import java.util.List;

/**
 * 分页响应 VO（对外字段驼峰）
 *
 * @param <T> 列表元素类型
 */
@Data
public class PageVO<T> {

    /** 总条数 */
    private long total;

    /** 总页数 */
    private long pages;

    /** 当前页码（从 1 开始） */
    private long pageNum;

    /** 每页条数 */
    private long pageSize;

    /** 当前页数据 */
    private List<T> list;

    public static <E, T> PageVO<T> of(Page<E> page, List<T> list) {
        PageVO<T> vo = new PageVO<>();
        vo.setTotal(page.getTotal());
        vo.setPages(page.getPages());
        vo.setPageNum(page.getCurrent());
        vo.setPageSize(page.getSize());
        vo.setList(list);
        return vo;
    }

    /**
     * 空页（用于过滤器提前短路，不发数据库查询）
     */
    public static <T> PageVO<T> empty(long pageNum, long pageSize) {
        PageVO<T> vo = new PageVO<>();
        vo.setTotal(0);
        vo.setPages(0);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setList(List.of());
        return vo;
    }
}
