package com.huang.redblack.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.huang.redblack.commen.constant.ExceptionConstant;
import com.huang.redblack.commen.constant.MerchantConstant;
import com.huang.redblack.commen.context.LoginUser;
import com.huang.redblack.commen.exception.BusinessException;
import com.huang.redblack.commen.result.PageVO;
import com.huang.redblack.commen.utils.CursorUtils;
import com.huang.redblack.mapper.MerchantMapper;
import com.huang.redblack.mapper.MerchantReviewMapper;
import com.huang.redblack.mapper.ReviewImageMapper;
import com.huang.redblack.mapper.ReviewLikeMapper;
import com.huang.redblack.mapper.ReviewReplyMapper;
import com.huang.redblack.mapper.UsersMapper;
import com.huang.redblack.pojo.dto.ReviewCreateDTO;
import com.huang.redblack.pojo.dto.ReviewUpdateDTO;
import com.huang.redblack.pojo.entity.Merchant;
import com.huang.redblack.pojo.entity.MerchantReview;
import com.huang.redblack.pojo.entity.ReviewImage;
import com.huang.redblack.pojo.entity.ReviewLike;
import com.huang.redblack.pojo.entity.ReviewReply;
import com.huang.redblack.pojo.entity.Users;
import com.huang.redblack.pojo.vo.BatchActionResultVO;
import com.huang.redblack.pojo.vo.MerchantReviewListVO;
import com.huang.redblack.pojo.vo.ReviewVO;
import com.huang.redblack.service.MerchantReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商家评论 Service 实现
 * <p>
 * 设计要点：
 * <ul>
 *   <li>一人一商家一条：先查给友好错误，唯一索引 uk_review_merchant_user 兜底并发（DuplicateKeyException → 409）；</li>
 *   <li>审核状态流转用条件更新（CAS），双击/并发不会重复加减统计；</li>
 *   <li>商家冗余统计（score_sum_half / review_count）与状态变更同事务增量维护；</li>
 *   <li>用户删除物理删除（软删会占死唯一索引，删后无法重新评论）；管理员下架用 HIDDEN。</li>
 * </ul>
 */
@Service
public class MerchantReviewServiceImpl
        extends ServiceImpl<MerchantReviewMapper, MerchantReview> implements MerchantReviewService {

    @Autowired
    private MerchantMapper merchantMapper;

    @Autowired
    private ReviewImageMapper reviewImageMapper;

    @Autowired
    private ReviewLikeMapper reviewLikeMapper;

    @Autowired
    private ReviewReplyMapper reviewReplyMapper;

    @Autowired
    private UsersMapper usersMapper;

    // ==================== 学生侧 ====================

    @Override
    public MerchantReviewListVO listByMerchant(BigInteger merchantId, String cursor, Integer pageSize,
                                                LoginUser user) {
        Merchant merchant = getApprovedMerchant(merchantId);

        long ps = pageSize == null || pageSize < 1
                ? MerchantConstant.PAGE_SIZE_DEFAULT
                : Math.min(pageSize, MerchantConstant.PAGE_SIZE_MAX);

        // 游标上下文指纹：绑定商家维度（拿商家 A 的游标请求商家 B 一律 400）
        String fingerprint = CursorUtils.fingerprint("m=" + merchantId + ";st=approved");

        // 已通过评论游标分页（created_at DESC, id DESC）
        LambdaQueryWrapper<MerchantReview> wrapper = new LambdaQueryWrapper<MerchantReview>()
                .eq(MerchantReview::getMerchantId, merchantId)
                .eq(MerchantReview::getStatus, MerchantConstant.REVIEW_APPROVED);

        if (cursor != null && !cursor.isBlank()) {
            applyReviewCursor(wrapper, cursor, fingerprint);
        }
        wrapper.orderByDesc(MerchantReview::getCreatedAt)
                .orderByDesc(MerchantReview::getId)
                .last("LIMIT " + (ps + 1));

        List<MerchantReview> records = baseMapper.selectList(wrapper);
        boolean hasNext = records.size() > ps;
        if (hasNext) {
            records = records.subList(0, (int) ps);
        }
        String nextCursor = null;
        if (hasNext && !records.isEmpty()) {
            MerchantReview last = records.get(records.size() - 1);
            nextCursor = CursorUtils.ofCreatedAtId(last.getCreatedAt(), last.getId(), fingerprint);
        }

        // 响应结构与其它列表接口同构：list/pageSize/hasNext/nextCursor 平铺在顶层
        MerchantReviewListVO vo = new MerchantReviewListVO();
        vo.setList(toReviewVOs(records, merchant.getName(), user.getId()));
        vo.setPageSize(ps);
        vo.setHasNext(hasNext);
        vo.setNextCursor(nextCursor);

        // 当前用户自己的未通过评论仅首页返回（通常 0~1 条）
        if (cursor == null || cursor.isBlank()) {
            List<MerchantReview> myReviews = lambdaQuery()
                    .eq(MerchantReview::getMerchantId, merchantId)
                    .eq(MerchantReview::getUserId, user.getId())
                    .ne(MerchantReview::getStatus, MerchantConstant.REVIEW_APPROVED)
                    .orderByDesc(MerchantReview::getCreatedAt)
                    .list();
            vo.setMyReviews(toReviewVOs(myReviews, merchant.getName(), user.getId()));
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigInteger create(BigInteger merchantId, ReviewCreateDTO dto, LoginUser user) {
        Merchant merchant = getApprovedMerchant(merchantId);

        int scoreHalf = validateScore(dto.getScore());
        String content = validateContent(dto.getContent());
        List<String> imageUrls = validateImages(dto.getImageUrls());

        // 先查一次给出友好错误；并发窗口由唯一索引兜底
        Long exists = lambdaQuery()
                .eq(MerchantReview::getMerchantId, merchantId)
                .eq(MerchantReview::getUserId, user.getId())
                .count();
        if (exists != null && exists > 0) {
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_ALREADY_REVIEWED);
        }

        MerchantReview review = new MerchantReview();
        review.setMerchantId(merchantId);
        review.setUserId(user.getId());
        review.setScoreHalf(scoreHalf);
        review.setContent(content);
        review.setStatus(MerchantConstant.REVIEW_PENDING);
        review.setCreatedAt(LocalDateTime.now());
        review.setUpdatedAt(LocalDateTime.now());
        try {
            save(review);
        } catch (DuplicateKeyException e) {
            // 并发重复插入：唯一索引拦截
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_ALREADY_REVIEWED);
        }

        insertImages(review.getId(), imageUrls);

        // TODO 二期（L1 信任直通）：连续 N 条通过且 0 驳回的用户可直接放行并累加统计，后台按比例抽检
        return review.getId();
    }

    @Override
    public ReviewVO getDetail(BigInteger reviewId, LoginUser user) {
        MerchantReview review = getOwnedReview(reviewId, user);
        return toReviewVOs(List.of(review), null, user.getId()).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(BigInteger reviewId, ReviewUpdateDTO dto, LoginUser user) {
        MerchantReview review = getOwnedReview(reviewId, user);

        int scoreHalf = validateScore(dto.getScore());
        String content = validateContent(dto.getContent());
        List<String> imageUrls = validateImages(dto.getImageUrls());

        // CAS：条件带 user_id + 旧状态快照。旧状态进 WHERE 是关键——
        // 与管理员 approve/hide 等状态流转并发时只有一方能成功，
        // 仅当“更新瞬间仍是已通过”才在下方扣统计，杜绝双重扣减。
        int rows = baseMapper.update(null, new UpdateWrapper<MerchantReview>()
                .eq("id", reviewId)
                .eq("user_id", user.getId())
                .eq("status", review.getStatus())
                .set("score_half", scoreHalf)
                .set("content", content)
                .set("like_count", 0)
                .set("status", MerchantConstant.REVIEW_PENDING)
                .set("reject_reason", null)
                .set("reviewed_by", null)
                .set("reviewed_at", null)
                .set("updated_at", LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_STATE_CONFLICT);
        }

        // CAS 已证明更新瞬间评论仍是读取时的状态：仅旧状态为已通过才扣统计（同事务）
        if (Objects.equals(review.getStatus(), MerchantConstant.REVIEW_APPROVED)) {
            subtractStats(review.getMerchantId(), review.getScoreHalf());
        }

        // 修改视为“旧评论作废”：清空点赞（物理删）、软删除所有回复（同事务）
        reviewLikeMapper.delete(new LambdaQueryWrapper<ReviewLike>()
                .eq(ReviewLike::getReviewId, reviewId));
        reviewReplyMapper.update(null, new UpdateWrapper<ReviewReply>()
                .eq("review_id", reviewId)
                .isNull("deleted_at")
                .set("deleted_at", LocalDateTime.now()));

        // 图片整体替换
        reviewImageMapper.delete(new LambdaQueryWrapper<ReviewImage>()
                .eq(ReviewImage::getReviewId, reviewId));
        insertImages(reviewId, imageUrls);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(BigInteger reviewId, LoginUser user) {
        MerchantReview review = getOwnedReview(reviewId, user);

        // 物理删除（软删会与唯一索引冲突，导致无法重新评论）
        if (Objects.equals(review.getStatus(), MerchantConstant.REVIEW_APPROVED)) {
            subtractStats(review.getMerchantId(), review.getScoreHalf());
        }
        // 评论物理删除，关联的点赞、回复、图片一并清理（否则残留孤儿数据）
        reviewLikeMapper.delete(new LambdaQueryWrapper<ReviewLike>()
                .eq(ReviewLike::getReviewId, reviewId));
        reviewReplyMapper.delete(new LambdaQueryWrapper<ReviewReply>()
                .eq(ReviewReply::getReviewId, reviewId));
        reviewImageMapper.delete(new LambdaQueryWrapper<ReviewImage>()
                .eq(ReviewImage::getReviewId, reviewId));
        removeById(reviewId);
    }

    @Override
    public List<ReviewVO> mine(Integer status, LoginUser user) {
        List<MerchantReview> reviews = lambdaQuery()
                .eq(MerchantReview::getUserId, user.getId())
                .eq(status != null, MerchantReview::getStatus, status)
                .orderByDesc(MerchantReview::getCreatedAt)
                .list();
        return toReviewVOs(reviews, null, user.getId());
    }

    @Override
    public List<ReviewVO> listMineByMerchant(BigInteger merchantId, BigInteger userId) {
        List<MerchantReview> reviews = lambdaQuery()
                .eq(MerchantReview::getMerchantId, merchantId)
                .eq(MerchantReview::getUserId, userId)
                .orderByDesc(MerchantReview::getCreatedAt)
                .list();
        return toReviewVOs(reviews, null, userId);
    }

    // ==================== 管理员侧 ====================

    @Override
    public PageVO<ReviewVO> adminPage(Integer status, String cursor, Integer pageSize) {
        long ps = pageSize == null || pageSize < 1
                ? MerchantConstant.PAGE_SIZE_DEFAULT
                : Math.min(pageSize, MerchantConstant.PAGE_SIZE_MAX);

        // 游标上下文指纹：绑定 status 筛选维度
        String fingerprint = CursorUtils.fingerprint("st=" + (status == null ? "all" : status));

        LambdaQueryWrapper<MerchantReview> wrapper = new LambdaQueryWrapper<MerchantReview>()
                .eq(status != null, MerchantReview::getStatus, status);

        if (cursor != null && !cursor.isBlank()) {
            applyReviewCursor(wrapper, cursor, fingerprint);
        }
        wrapper.orderByDesc(MerchantReview::getCreatedAt)
                .orderByDesc(MerchantReview::getId)
                .last("LIMIT " + (ps + 1));

        List<MerchantReview> records = baseMapper.selectList(wrapper);
        boolean hasNext = records.size() > ps;
        if (hasNext) {
            records = records.subList(0, (int) ps);
        }
        String nextCursor = null;
        if (hasNext && !records.isEmpty()) {
            MerchantReview last = records.get(records.size() - 1);
            nextCursor = CursorUtils.ofCreatedAtId(last.getCreatedAt(), last.getId(), fingerprint);
        }
        return PageVO.ofCursor(toReviewVOs(records, null, null), ps, hasNext, nextCursor);
    }

    /**
     * 评论游标条件拼接（固定排序 createdAt DESC, id DESC）。
     * 校验游标里的 sortField / sortOrder / 上下文指纹，并确保排序值可安全解析
     * （防恶意构造的合法壳游标），任一不符直接抛 400。
     */
    private void applyReviewCursor(LambdaQueryWrapper<MerchantReview> wrapper, String cursor, String expectedFingerprint) {
        String[] parts;
        try {
            parts = CursorUtils.decode(cursor);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "非法游标：" + e.getMessage());
        }
        if (parts.length < 5) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "游标格式错误");
        }
        String cursorSortField = parts[0];
        String cursorSortOrder = parts[1];
        if (!"createdAt".equals(cursorSortField) || !"desc".equalsIgnoreCase(cursorSortOrder)) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST,
                    "游标排序参数不匹配（评论列表固定按 createdAt desc 排序）");
        }
        if (!expectedFingerprint.equals(parts[2])) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST,
                    "游标与当前筛选条件不匹配，请从第一页重新加载");
        }
        LocalDateTime val;
        BigInteger id;
        try {
            val = LocalDateTime.parse(parts[3]);
            id = new BigInteger(parts[4]);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            // 恶意构造的合法壳游标（sortField/指纹正确、值是垃圾）统一转 400，不再 500
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "非法游标：排序值格式错误");
        }
        wrapper.and(w -> w.lt(MerchantReview::getCreatedAt, val)
                .or(o -> o.eq(MerchantReview::getCreatedAt, val)
                        .lt(MerchantReview::getId, id)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(BigInteger id, LoginUser admin) {
        MerchantReview review = getById(id);
        if (review == null) {
            throw new BusinessException(ExceptionConstant.NOT_FOUND, MerchantConstant.MSG_REVIEW_NOT_FOUND);
        }
        // CAS：仅待审核可流转为已通过
        int rows = baseMapper.update(null, new UpdateWrapper<MerchantReview>()
                .eq("id", id)
                .eq("status", MerchantConstant.REVIEW_PENDING)
                .set("status", MerchantConstant.REVIEW_APPROVED)
                .set("reviewed_by", admin.getId())
                .set("reviewed_at", LocalDateTime.now())
                .set("updated_at", LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_STATE_CONFLICT);
        }
        // 同事务累加商家统计
        addStats(review.getMerchantId(), review.getScoreHalf());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(BigInteger id, String reason, LoginUser admin) {
        String r = normalizeRejectReason(reason);
        int rows = baseMapper.update(null, new UpdateWrapper<MerchantReview>()
                .eq("id", id)
                .eq("status", MerchantConstant.REVIEW_PENDING)
                .set("status", MerchantConstant.REVIEW_REJECTED)
                .set("reject_reason", r)
                .set("reviewed_by", admin.getId())
                .set("reviewed_at", LocalDateTime.now())
                .set("updated_at", LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_STATE_CONFLICT);
        }
        // 待审核从未计入统计，驳回无需调整
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void hide(BigInteger id, LoginUser admin) {
        MerchantReview review = getById(id);
        if (review == null) {
            throw new BusinessException(ExceptionConstant.NOT_FOUND, MerchantConstant.MSG_REVIEW_NOT_FOUND);
        }
        // CAS：仅已通过可隐藏
        int rows = baseMapper.update(null, new UpdateWrapper<MerchantReview>()
                .eq("id", id)
                .eq("status", MerchantConstant.REVIEW_APPROVED)
                .set("status", MerchantConstant.REVIEW_HIDDEN)
                .set("reviewed_by", admin.getId())
                .set("reviewed_at", LocalDateTime.now())
                .set("updated_at", LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException(ExceptionConstant.CONFLICT, MerchantConstant.MSG_STATE_CONFLICT);
        }
        // 同事务扣减商家统计
        subtractStats(review.getMerchantId(), review.getScoreHalf());
    }

    // ==================== 批量审核 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchActionResultVO approveBatch(List<BigInteger> ids, LoginUser admin) {
        return batchAction(ids, admin, MerchantConstant.REVIEW_PENDING,
                MerchantConstant.REVIEW_APPROVED, null, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchActionResultVO rejectBatch(List<BigInteger> ids, String reason, LoginUser admin) {
        String r = normalizeRejectReason(reason);
        return batchAction(ids, admin, MerchantConstant.REVIEW_PENDING,
                MerchantConstant.REVIEW_REJECTED, r, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchActionResultVO hideBatch(List<BigInteger> ids, LoginUser admin) {
        return batchAction(ids, admin, MerchantConstant.REVIEW_APPROVED,
                MerchantConstant.REVIEW_HIDDEN, null, true);
    }

    /**
     * 批量审核通用实现（部分成功）。
     * 逐条 CAS 更新，失败的计入失败明细，成功的继续处理。
     * 商家统计在全部 CAS 完成后统一按成功记录更新。
     */
    private BatchActionResultVO batchAction(List<BigInteger> ids, LoginUser admin,
                                             int requiredStatus, int targetStatus,
                                             String rejectReason, boolean updateMerchantStats) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "审核列表不能为空");
        }
        if (ids.size() > 100) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "单次批量审核最多 100 条");
        }

        List<BigInteger> uniqueIds = ids.stream().distinct().toList();
        List<MerchantReview> reviews = baseMapper.selectBatchIds(uniqueIds);
        Map<BigInteger, MerchantReview> reviewMap = reviews.stream()
                .collect(Collectors.toMap(MerchantReview::getId, r -> r));

        List<BatchActionResultVO.FailureItem> failures = new ArrayList<>();
        List<MerchantReview> operable = new ArrayList<>();

        for (BigInteger id : uniqueIds) {
            MerchantReview review = reviewMap.get(id);
            if (review == null) {
                failures.add(new BatchActionResultVO.FailureItem(id, "评论不存在"));
                continue;
            }
            if (review.getStatus() == null || review.getStatus() != requiredStatus) {
                failures.add(new BatchActionResultVO.FailureItem(id,
                        "状态冲突（当前" + statusName(review.getStatus()) + "，需要" + statusName(requiredStatus) + "）"));
                continue;
            }
            operable.add(review);
        }

        List<MerchantReview> success = new ArrayList<>();
        for (MerchantReview review : operable) {
            UpdateWrapper<MerchantReview> uw = new UpdateWrapper<MerchantReview>()
                    .eq("id", review.getId())
                    .eq("status", requiredStatus)
                    .set("status", targetStatus)
                    .set("reviewed_by", admin.getId())
                    .set("reviewed_at", LocalDateTime.now())
                    .set("updated_at", LocalDateTime.now());
            if (rejectReason != null) {
                uw.set("reject_reason", rejectReason);
            }
            int rows = baseMapper.update(null, uw);
            if (rows > 0) {
                success.add(review);
            } else {
                failures.add(new BatchActionResultVO.FailureItem(review.getId(),
                        "并发冲突（已被其他管理员处理）"));
            }
        }

        if (updateMerchantStats && !success.isEmpty()) {
            Map<BigInteger, List<MerchantReview>> byMerchant = success.stream()
                    .collect(Collectors.groupingBy(MerchantReview::getMerchantId));
            for (Map.Entry<BigInteger, List<MerchantReview>> entry : byMerchant.entrySet()) {
                int sum = entry.getValue().stream().mapToInt(MerchantReview::getScoreHalf).sum();
                int count = entry.getValue().size();
                if (targetStatus == MerchantConstant.REVIEW_APPROVED) {
                    merchantMapper.update(null, new UpdateWrapper<Merchant>()
                            .eq("id", entry.getKey())
                            .setSql("score_sum_half = score_sum_half + " + sum)
                            .setSql("review_count = review_count + " + count));
                } else if (targetStatus == MerchantConstant.REVIEW_HIDDEN) {
                    merchantMapper.update(null, new UpdateWrapper<Merchant>()
                            .eq("id", entry.getKey())
                            .setSql("score_sum_half = GREATEST(score_sum_half - " + sum + ", 0)")
                            .setSql("review_count = GREATEST(review_count - " + count + ", 0)"));
                }
            }
        }

        return new BatchActionResultVO(success.size(), failures);
    }

    private String normalizeRejectReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return "内容不符合社区规范";
        }
        String r = reason.trim();
        if (r.length() > 200) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "驳回原因不能超过 200 字");
        }
        return r;
    }

    private String statusName(Integer status) {
        return switch (status == null ? -1 : status) {
            case 0 -> "待审核";
            case 1 -> "已通过";
            case 2 -> "已驳回";
            case 3 -> "已隐藏";
            default -> "未知";
        };
    }

    // ==================== 内部工具 ====================

    /** 商家必须存在、未删除且已上架（学生视角） */
    private Merchant getApprovedMerchant(BigInteger merchantId) {
        Merchant merchant = merchantMapper.selectById(merchantId);
        if (merchant == null
                || merchant.getDeletedAt() != null
                || merchant.getStatus() != MerchantConstant.MERCHANT_APPROVED) {
            throw new BusinessException(ExceptionConstant.NOT_FOUND, MerchantConstant.MSG_MERCHANT_NOT_FOUND);
        }
        return merchant;
    }

    /** 评论必须存在且属于当前用户 */
    private MerchantReview getOwnedReview(BigInteger reviewId, LoginUser user) {
        MerchantReview review = getById(reviewId);
        if (review == null) {
            throw new BusinessException(ExceptionConstant.NOT_FOUND, MerchantConstant.MSG_REVIEW_NOT_FOUND);
        }
        if (!Objects.equals(review.getUserId(), user.getId())) {
            throw new BusinessException(ExceptionConstant.FORBIDDEN, MerchantConstant.MSG_NOT_REVIEW_OWNER);
        }
        return review;
    }

    /** 校验 0.5 粒度评分，返回半星值（1~10） */
    private int validateScore(Double score) {
        if (score == null) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, MerchantConstant.MSG_SCORE_INVALID);
        }
        double doubled = score * 2;
        if (doubled != Math.floor(doubled)) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, MerchantConstant.MSG_SCORE_INVALID);
        }
        int half = (int) doubled;
        if (half < MerchantConstant.SCORE_HALF_MIN || half > MerchantConstant.SCORE_HALF_MAX) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, MerchantConstant.MSG_SCORE_INVALID);
        }
        return half;
    }

    private String validateContent(String content) {
        if (content == null) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, MerchantConstant.MSG_CONTENT_INVALID);
        }
        String trimmed = content.trim();
        if (trimmed.isEmpty() || trimmed.length() > MerchantConstant.CONTENT_MAX) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, MerchantConstant.MSG_CONTENT_INVALID);
        }
        return trimmed;
    }

    private List<String> validateImages(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return List.of();
        }
        if (imageUrls.size() > MerchantConstant.IMAGE_MAX) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, MerchantConstant.MSG_IMAGE_TOO_MANY);
        }
        return imageUrls.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(u -> !u.isEmpty() && u.length() <= 500)
                .collect(Collectors.toList());
    }

    private void insertImages(BigInteger reviewId, List<String> imageUrls) {
        int order = 0;
        for (String url : imageUrls) {
            ReviewImage image = new ReviewImage();
            image.setReviewId(reviewId);
            image.setUrl(url);
            image.setSortOrder(order++);
            image.setCreatedAt(LocalDateTime.now());
            reviewImageMapper.insert(image);
        }
    }

    /** 累加商家冗余统计（半星值在调用方已校验为安全 int，无注入风险） */
    private void addStats(BigInteger merchantId, Integer scoreHalf) {
        int half = scoreHalf == null ? 0 : scoreHalf;
        merchantMapper.update(null, new UpdateWrapper<Merchant>()
                .eq("id", merchantId)
                .setSql("score_sum_half = score_sum_half + " + half)
                .setSql("review_count = review_count + 1"));
    }

    /**
     * 扣减商家冗余统计（半星值在调用方已校验为安全 int，无注入风险）。
     * <p>
     * GREATEST 下限保护：即使某条调用路径失误（如历史数据导致重复扣减），
     * 统计也最低归 0，不会打成负数让平均分失真且无自愈手段。
     */
    private void subtractStats(BigInteger merchantId, Integer scoreHalf) {
        int half = scoreHalf == null ? 0 : scoreHalf;
        merchantMapper.update(null, new UpdateWrapper<Merchant>()
                .eq("id", merchantId)
                .setSql("score_sum_half = GREATEST(score_sum_half - " + half + ", 0)")
                .setSql("review_count = GREATEST(review_count - 1, 0)"));
    }

    /**
     * 实体转 VO：昵称、商家名、图片、点赞状态批量子查询，避免 N+1。
     *
     * @param fixedMerchantName 同一商家列表复用的商家名（跨商家场景传 null 自动补齐）
     * @param currentUserId     当前登录用户 id（用于回显“我是否已赞”，传 null 则不填充）
     */
    private List<ReviewVO> toReviewVOs(List<MerchantReview> reviews, String fixedMerchantName,
                                       BigInteger currentUserId) {
        if (reviews == null || reviews.isEmpty()) {
            return List.of();
        }

        // 昵称映射（展示昵称，其余匿名）
        Set<BigInteger> userIds = reviews.stream().map(MerchantReview::getUserId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<BigInteger, String> nicknameMap = userIds.isEmpty() ? Map.of()
                : usersMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(Users::getId,
                                u -> u.getUsername() == null ? "" : u.getUsername()));

        // 商家名映射
        Map<BigInteger, String> merchantNameMap;
        if (fixedMerchantName != null) {
            // 同一商家列表内所有评论 merchantId 相同，必须提供 merge 函数防重复键 500
            merchantNameMap = reviews.stream()
                    .collect(Collectors.toMap(MerchantReview::getMerchantId, r -> fixedMerchantName,
                            (a, b) -> a));
        } else {
            Set<BigInteger> merchantIds = reviews.stream().map(MerchantReview::getMerchantId)
                    .filter(Objects::nonNull).collect(Collectors.toSet());
            merchantNameMap = merchantIds.isEmpty() ? Map.of()
                    : merchantMapper.selectBatchIds(merchantIds).stream()
                            .collect(Collectors.toMap(Merchant::getId,
                                    m -> m.getName() == null ? "" : m.getName()));
        }

        // 图片映射
        Set<BigInteger> reviewIds = reviews.stream().map(MerchantReview::getId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<BigInteger, List<String>> imageMap = new HashMap<>();
        if (!reviewIds.isEmpty()) {
            reviewImageMapper.selectList(new LambdaQueryWrapper<ReviewImage>()
                            .in(ReviewImage::getReviewId, reviewIds)
                            .orderByAsc(ReviewImage::getSortOrder))
                    .forEach(img -> imageMap
                            .computeIfAbsent(img.getReviewId(), k -> new ArrayList<>())
                            .add(img.getUrl()));
        }

        // 点赞状态映射：批量查当前用户赞过哪些评论，填充 liked 字段
        final Set<BigInteger> likedIds;
        if (currentUserId != null && !reviewIds.isEmpty()) {
            likedIds = reviewLikeMapper.selectList(new LambdaQueryWrapper<ReviewLike>()
                            .in(ReviewLike::getReviewId, reviewIds)
                            .eq(ReviewLike::getUserId, currentUserId))
                    .stream().map(ReviewLike::getReviewId)
                    .collect(Collectors.toSet());
        } else {
            likedIds = Set.of();
        }

        return reviews.stream().map(r -> {
            ReviewVO vo = new ReviewVO();
            vo.setId(r.getId());
            vo.setMerchantId(r.getMerchantId());
            vo.setMerchantName(merchantNameMap.getOrDefault(r.getMerchantId(), ""));
            vo.setNickname(nicknameMap.getOrDefault(r.getUserId(), ""));
            vo.setScore(r.getScoreHalf() == null ? null : r.getScoreHalf() / 2.0);
            vo.setContent(r.getContent());
            vo.setLikeCount(r.getLikeCount());
            vo.setLiked(currentUserId != null ? likedIds.contains(r.getId()) : null);
            vo.setImageUrls(imageMap.getOrDefault(r.getId(), List.of()));
            vo.setStatus(r.getStatus());
            // 驳回原因仅出现在本人/管理员查询场景，公开列表恒为 null
            vo.setRejectReason(r.getRejectReason());
            vo.setCreatedAt(r.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
    }
}
