package com.huang.redblack.commen.result;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 分页响应 VO（对外字段驼峰）
 *
 * @param <T> 列表元素类型
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
public class PageVO<T> {

    /** 总条数（游标分页时不返回） */
    private Long total;

    /** 总页数（游标分页时不返回） */
    private Long pages;

    /** 当前页码（从 1 开始；游标分页时不返回） */
    private Long pageNum;

    /** 每页条数 */
    private long pageSize;

    /** 当前页数据 */
    private List<T> list;

    /** 是否还有下一页（游标分页用） */
    private boolean hasNext;

    /** 下一页游标（游标分页用；无下一页时为 null） */
    private String nextCursor;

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
        vo.setTotal(0L);
        vo.setPages(0L);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setList(List.of());
        vo.setHasNext(false);
        vo.setNextCursor(null);
        return vo;
    }

    /**
     * 游标分页页（无 total/pages/pageNum）
     */
    public static <T> PageVO<T> ofCursor(List<T> list, long pageSize,
                                          boolean hasNext, String nextCursor) {
        PageVO<T> vo = new PageVO<>();
        vo.setList(list);
        vo.setPageSize(pageSize);
        vo.setHasNext(hasNext);
        vo.setNextCursor(nextCursor);
        // total / pages / pageNum 保持 null，前端不展示
        return vo;
    }
}
