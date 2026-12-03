package com.huang.redblack.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.huang.redblack.commen.constant.ExceptionConstant;
import com.huang.redblack.commen.constant.MerchantConstant;
import com.huang.redblack.commen.context.LoginUser;
import com.huang.redblack.commen.exception.BusinessException;
import com.huang.redblack.commen.result.PageVO;
import com.huang.redblack.mapper.CategoryMapper;
import com.huang.redblack.mapper.MerchantMapper;
import com.huang.redblack.mapper.MerchantTagMapper;
import com.huang.redblack.mapper.TagMapper;
import com.huang.redblack.pojo.dto.MerchantQueryDTO;
import com.huang.redblack.pojo.dto.MerchantSubmitDTO;
import com.huang.redblack.pojo.entity.Category;
import com.huang.redblack.pojo.entity.Merchant;
import com.huang.redblack.pojo.entity.MerchantTag;
import com.huang.redblack.pojo.entity.Tag;
import com.huang.redblack.pojo.vo.MerchantDetailVO;
import com.huang.redblack.pojo.vo.MerchantSummaryVO;
import com.huang.redblack.pojo.vo.MyMerchantVO;
import com.huang.redblack.pojo.vo.ReviewVO;
import com.huang.redblack.service.MerchantReviewService;
import com.huang.redblack.service.MerchantService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商家 Service 实现
 * <p>
 * 设计要点：
 * <ul>
 *   <li>列表只查 APPROVED 且未软删，排序字段走白名单（防 SQL 注入）；</li>
 *   <li>审核状态流转用条件更新（CAS）：UPDATE ... WHERE status=PENDING，双击/并发不重复计数；</li>
 *   <li>名称规范化（去空格转小写）做重复检测，二期补地址相似度与“合并”功能。</li>
 * </ul>
 */
@Service
public class MerchantServiceImpl extends ServiceImpl<MerchantMapper, Merchant> implements MerchantService {

    /** 排序字段白名单：入参 → 数据库列 */
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "avgScore", "score_sum_half",
            "reviewCount", "review_count",
            "createdAt", "created_at"
    );

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private TagMapper tagMapper;

    @Autowired
    private MerchantTagMapper merchantTagMapper;

    @Autowired
    private MerchantReviewService merchantReviewService;

    // ==================== 学生侧 ====================

    @Override
    public PageVO<MerchantSummaryVO> page(MerchantQueryDTO query) {
        // 学生列表固定只看已上架，忽略入参 status
        return pageInternal(query, MerchantConstant.MERCHANT_APPROVED);
    }

    @Override
    public MerchantDetailVO detail(BigInteger id, LoginUser user) {
        Merchant merchant = lambdaQuery()
                .eq(Merchant::getId, id)
                .isNull(Merchant::getDeletedAt)
                .one();
        if (merchant == null || merchant.getStatus() != MerchantConstant.MERCHANT_APPROVED) {
            throw new BusinessException(ExceptionConstant.NOT_FOUND, MerchantConstant.MSG_MERCHANT_NOT_FOUND);
        }

        MerchantDetailVO vo = new MerchantDetailVO();
        vo.setId(merchant.getId());
        vo.setName(merchant.getName());
        vo.setCategoryName(categoryName(merchant.getCategoryId()));
        vo.setAddress(merchant.getAddress());
        vo.setCoverUrl(merchant.getCoverUrl());
        vo.setDescription(merchant.getDescription());
        vo.setAvgScore(calcAvgScore(merchant));
        vo.setReviewCount(nvl(merchant.getReviewCount()));
        vo.setTags(tagNamesOf(List.of(merchant.getId())).getOrDefault(merchant.getId(), List.of()));
        vo.setCreatedAt(merchant.getCreatedAt());
        // 当前用户在该商家下的全部评论（含待审/驳回），供详情页“我的评论”回显
        vo.setMyReviews(merchantReviewService.listMineByMerchant(merchant.getId(), user.getId()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigInteger submit(MerchantSubmitDTO dto, LoginUser user) {
        String name = requireText(dto.getName(), 1, 100, "商家名称不能为空且不超过 100 字");
        String address = optionalText(dto.getAddress(), 200);
        String description = optionalText(dto.getDescription(), 1000);
        String coverUrl = optionalText(dto.getCoverUrl(), 500);

        // 分类必须存在且启用
        Category category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null || category.getStatus() == null || category.getStatus() != 1) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "分类不存在或已停用");
        }
        // 标签去重并校验存在
        List<BigInteger> tagIds = distinctTags(dto.getTagIds());

        // 规范化名称做重复检测（一期：精确匹配；二期：地址相似度提示 + 管理员合并）
        String normalized = name.toLowerCase().replaceAll("\\s+", "");
        Long dupCount = lambdaQuery()
                .eq(Merchant::getNormalizedName, normalized)
                .isNull(Merchant::getDeletedAt)
                .count();
        if (dupCount != null && dupCount > 0) {
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_MERCHANT_ALREADY_EXISTS);
        }

        Merchant merchant = new Merchant();
        merchant.setName(name);
        merchant.setNormalizedName(normalized);
        merchant.setCategoryId(category.getId());
        merchant.setAddress(address);
        merchant.setCoverUrl(coverUrl);
        merchant.setDescription(description);
        merchant.setStatus(MerchantConstant.MERCHANT_PENDING);
        merchant.setSubmittedBy(user.getId());
        merchant.setScoreSumHalf(0);
        merchant.setReviewCount(0);
        merchant.setCreatedAt(LocalDateTime.now());
        merchant.setUpdatedAt(LocalDateTime.now());
        save(merchant);

        saveTags(merchant.getId(), tagIds);
        return merchant.getId();
    }

    @Override
    public List<MyMerchantVO> mine(LoginUser user) {
        List<Merchant> merchants = lambdaQuery()
                .eq(Merchant::getSubmittedBy, user.getId())
                .isNull(Merchant::getDeletedAt)
                .orderByDesc(Merchant::getCreatedAt)
                .list();
        Map<BigInteger, String> categoryNameMap = categoryNameMap();
        return merchants.stream().map(m -> {
            MyMerchantVO vo = new MyMerchantVO();
            vo.setId(m.getId());
            vo.setName(m.getName());
            vo.setCategoryName(categoryNameMap.getOrDefault(m.getCategoryId(), ""));
            vo.setStatus(m.getStatus());
            vo.setRejectReason(m.getRejectReason());
            vo.setCreatedAt(m.getCreatedAt());
            return vo;
        }).toList();
    }

    // ==================== 管理员侧 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigInteger adminCreate(MerchantSubmitDTO dto, LoginUser admin) {
        String name = requireText(dto.getName(), 1, 100, "商家名称不能为空且不超过 100 字");
        Category category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "分类不存在");
        }
        List<BigInteger> tagIds = distinctTags(dto.getTagIds());
        String normalized = name.toLowerCase().replaceAll("\\s+", "");

        Merchant merchant = new Merchant();
        merchant.setName(name);
        merchant.setNormalizedName(normalized);
        merchant.setCategoryId(category.getId());
        merchant.setAddress(optionalText(dto.getAddress(), 200));
        merchant.setCoverUrl(optionalText(dto.getCoverUrl(), 500));
        merchant.setDescription(optionalText(dto.getDescription(), 1000));
        merchant.setStatus(MerchantConstant.MERCHANT_APPROVED);
        merchant.setSubmittedBy(admin.getId());
        merchant.setReviewedBy(admin.getId());
        merchant.setReviewedAt(LocalDateTime.now());
        merchant.setScoreSumHalf(0);
        merchant.setReviewCount(0);
        merchant.setCreatedAt(LocalDateTime.now());
        merchant.setUpdatedAt(LocalDateTime.now());
        save(merchant);
        saveTags(merchant.getId(), tagIds);
        return merchant.getId();
    }

    @Override
    public PageVO<MerchantSummaryVO> adminPage(MerchantQueryDTO query) {
        // 管理员可按 status 过滤（null = 全部状态）
        return pageInternal(query, null);
    }

    @Override
    public void approve(BigInteger id, LoginUser admin) {
        // CAS：仅待审核可流转为已上架，避免双击/并发重复处理
        int rows = baseMapper.update(null, new UpdateWrapper<Merchant>()
                .eq("id", id)
                .eq("status", MerchantConstant.MERCHANT_PENDING)
                .isNull("deleted_at")
                .set("status", MerchantConstant.MERCHANT_APPROVED)
                .set("reviewed_by", admin.getId())
                .set("reviewed_at", LocalDateTime.now())
                .set("updated_at", LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_STATE_CONFLICT);
        }
    }

    @Override
    public void reject(BigInteger id, String reason, LoginUser admin) {
        String r = requireText(reason, 1, 200, "驳回原因不能为空且不超过 200 字");
        int rows = baseMapper.update(null, new UpdateWrapper<Merchant>()
                .eq("id", id)
                .eq("status", MerchantConstant.MERCHANT_PENDING)
                .isNull("deleted_at")
                .set("status", MerchantConstant.MERCHANT_REJECTED)
                .set("reject_reason", r)
                .set("reviewed_by", admin.getId())
                .set("reviewed_at", LocalDateTime.now())
                .set("updated_at", LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_STATE_CONFLICT);
        }
    }

    @Override
    public void offline(BigInteger id, LoginUser admin) {
        int rows = baseMapper.update(null, new UpdateWrapper<Merchant>()
                .eq("id", id)
                .eq("status", MerchantConstant.MERCHANT_APPROVED)
                .isNull("deleted_at")
                .set("status", MerchantConstant.MERCHANT_OFFLINE)
                .set("updated_at", LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_STATE_CONFLICT);
        }
        // 商家下架后其评论不再对外展示：列表/详情入口对非 APPROVED 一律 404，评论随商家一起隐没
    }

    // ==================== 内部工具 ====================

    /**
     * 分页查询内部实现
     *
     * @param forceStatus 强制状态（学生侧传 APPROVED，忽略入参；管理员侧传 null 走入参过滤）
     */
    private PageVO<MerchantSummaryVO> pageInternal(MerchantQueryDTO query, Integer forceStatus) {
        long pageNum = query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
        long pageSize = query.getPageSize() == null || query.getPageSize() < 1
                ? MerchantConstant.PAGE_SIZE_DEFAULT
                : Math.min(query.getPageSize(), MerchantConstant.PAGE_SIZE_MAX);

        // 排序白名单：入参映射为数据库列，未匹配走默认，防止 order by 注入
        String sortField = query.getSortField() == null ? "avgScore" : query.getSortField();
        //没有默认按评分排序
        String column = SORT_COLUMNS.getOrDefault(sortField, "score_sum_half");
        //排序规则
        boolean asc = "asc".equalsIgnoreCase(query.getSortOrder());

        QueryWrapper<Merchant> wrapper = new QueryWrapper<>();
        wrapper.isNull("deleted_at");
        //查询商家状态
        Integer status = forceStatus != null ? forceStatus : query.getStatus();
        if (status != null) {
            wrapper.eq("status", status);
        }
        if (query.getCategoryId() != null) {
            wrapper.eq("category_id", query.getCategoryId());
        }
        String keyword = trimToNull(query.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like("name", keyword).or().like("address", keyword));
        }
        if (query.getTagIds() != null && !query.getTagIds().isEmpty()) {
            // 按标签过滤：先查出打了这些标签的商家 id（注意过滤列是 tag_id，不是 merchant_id）
            List<BigInteger> merchantIds = merchantTagMapper.selectList(
                            new LambdaQueryWrapper<MerchantTag>().in(MerchantTag::getTagId, query.getTagIds()))
                    .stream().map(MerchantTag::getMerchantId).distinct().collect(Collectors.toList());
            if (merchantIds.isEmpty()) {
                return PageVO.empty(pageNum, pageSize);
            }
            wrapper.in("id", merchantIds);
        }
        wrapper.orderBy(true, asc, column);
        if (!"id".equals(column)) {
            wrapper.orderByAsc("id"); // 次级排序保证分页稳定
        }

        Page<Merchant> page = this.page(new Page<>(pageNum, pageSize), wrapper);
        List<Merchant> records = page.getRecords();
        Map<BigInteger, String> categoryNameMap = categoryNameMap();
        Map<BigInteger, List<String>> tagMap = tagNamesOf(
                records.stream().map(Merchant::getId).collect(Collectors.toList()));

        List<MerchantSummaryVO> list = records.stream()
                .map(m -> toSummary(m, categoryNameMap, tagMap))
                .collect(Collectors.toList());
        return PageVO.of(page, list);
    }

    private MerchantSummaryVO toSummary(Merchant m,
                                        Map<BigInteger, String> categoryNameMap,
                                        Map<BigInteger, List<String>> tagMap) {
        MerchantSummaryVO vo = new MerchantSummaryVO();
        vo.setId(m.getId());
        vo.setName(m.getName());
        vo.setCategoryName(categoryNameMap.getOrDefault(m.getCategoryId(), ""));
        vo.setCoverUrl(m.getCoverUrl());
        vo.setAvgScore(calcAvgScore(m));
        vo.setReviewCount(nvl(m.getReviewCount()));
        vo.setTags(tagMap.getOrDefault(m.getId(), List.of()));
        return vo;
    }

    /** 平均分 = scoreSumHalf / 2 / reviewCount，一位小数；无评论为 0.0 */
    private Double calcAvgScore(Merchant m) {
        int count = nvl(m.getReviewCount());
        int sum = nvl(m.getScoreSumHalf());
        if (count <= 0) {
            return 0.0;
        }
        return Math.round(sum / 2.0 / count * 10) / 10.0;
    }

    private Map<BigInteger, String> categoryNameMap() {
        return categoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
    }

    private String categoryName(BigInteger categoryId) {
        if (categoryId == null) {
            return "";
        }
        Category category = categoryMapper.selectById(categoryId);
        return category == null ? "" : category.getName();
    }

    /** 批量取商家标签名：merchantId → [tag 名] */
    private Map<BigInteger, List<String>> tagNamesOf(List<BigInteger> merchantIds) {
        if (merchantIds == null || merchantIds.isEmpty()) {
            return Map.of();
        }
        List<MerchantTag> rels = merchantTagMapper.selectList(
                new LambdaQueryWrapper<MerchantTag>().in(MerchantTag::getMerchantId, merchantIds));
        if (rels.isEmpty()) {
            return Map.of();
        }
        Set<BigInteger> tagIds = rels.stream().map(MerchantTag::getTagId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<BigInteger, String> tagNameMap = tagIds.isEmpty() ? Map.of()
                : tagMapper.selectBatchIds(tagIds).stream()
                        .collect(Collectors.toMap(Tag::getId, Tag::getName));

        Map<BigInteger, List<String>> result = new HashMap<>();
        for (MerchantTag rel : rels) {
            if (rel.getMerchantId() == null) {
                continue;
            }
            result.computeIfAbsent(rel.getMerchantId(), k -> new ArrayList<>())
                    .add(tagNameMap.getOrDefault(rel.getTagId(), ""));
        }
        return result;
    }

    private void saveTags(BigInteger merchantId, List<BigInteger> tagIds) {
        Set<BigInteger> seen = new HashSet<>();
        for (BigInteger tagId : tagIds) {
            if (tagId == null || !seen.add(tagId)) {
                continue;
            }
            MerchantTag rel = new MerchantTag();
            rel.setMerchantId(merchantId);
            rel.setTagId(tagId);
            rel.setCreatedAt(LocalDateTime.now());
            merchantTagMapper.insert(rel);
        }
    }

    /** 标签入参校验：去重 + 存在性 */
    private List<BigInteger> distinctTags(List<BigInteger> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        List<BigInteger> distinct = tagIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (distinct.size() > 10) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "标签最多选择 10 个");
        }
        if (!distinct.isEmpty()) {
            long existCount = tagMapper.selectCount(
                    new LambdaQueryWrapper<Tag>().in(Tag::getId, distinct));
            if (existCount != distinct.size()) {
                throw new BusinessException(ExceptionConstant.BAD_REQUEST, "存在无效标签");
            }
        }
        return distinct;
    }

    private String requireText(String value, int min, int max, String message) {
        String v = trimToNull(value);
        if (v == null || v.length() < min || v.length() > max) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, message);
        }
        return v;
    }

    private String optionalText(String value, int max) {
        String v = trimToNull(value);
        if (v != null && v.length() > max) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "内容长度超过限制");
        }
        return v;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
