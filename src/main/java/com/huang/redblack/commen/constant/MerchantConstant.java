package com.huang.redblack.commen.constant;

/**
 * 商家模块常量：状态值、业务限制与提示信息
 * <p>
 * 状态码复用 {@link ExceptionConstant} 中的基础码（400/401/403/404/409/429）。
 */
public class MerchantConstant {

    // ==================== 商家状态 ====================
    /** 待审核 */
    public static final int MERCHANT_PENDING = 0;
    /** 已上架 */
    public static final int MERCHANT_APPROVED = 1;
    /** 已驳回 */
    public static final int MERCHANT_REJECTED = 2;
    /** 已下架 */
    public static final int MERCHANT_OFFLINE = 3;

    // ==================== 评论状态 ====================
    /** 待审核 */
    public static final int REVIEW_PENDING = 0;
    /** 已通过 */
    public static final int REVIEW_APPROVED = 1;
    /** 已驳回 */
    public static final int REVIEW_REJECTED = 2;
    /** 已隐藏（管理员操作，区别于驳回） */
    public static final int REVIEW_HIDDEN = 3;

    // ==================== 角色 ====================
    /** 普通用户（学生） */
    public static final int ROLE_STUDENT = 1;
    /** 管理员 */
    public static final int ROLE_ADMIN = 100;

    // ==================== 业务限制 ====================
    /** 半星评分下限（0.5 星） */
    public static final int SCORE_HALF_MIN = 1;
    /** 半星评分上限（5 星） */
    public static final int SCORE_HALF_MAX = 10;
    /** 评论内容最大长度 */
    public static final int CONTENT_MAX = 500;
    /** 评论图片最大数量 */
    public static final int IMAGE_MAX = 3;
    /** 单页最大条数 */
    public static final int PAGE_SIZE_MAX = 100;
    /** 单页默认条数 */
    public static final int PAGE_SIZE_DEFAULT = 10;
    /** 标签提交/筛选最大数量（查询路径防超大 IN 列表，提交路径同限） */
    public static final int TAG_FILTER_MAX = 10;

    // ==================== 提示信息 ====================
    /** 商家不存在或未上架 */
    public static final String MSG_MERCHANT_NOT_FOUND = "商家不存在或未上架";
    /** 评论不存在 */
    public static final String MSG_REVIEW_NOT_FOUND = "评论不存在";
    /** 只能操作自己的评论 */
    public static final String MSG_NOT_REVIEW_OWNER = "只能操作自己的评论";
    /** 已评论过该商家 */
    public static final String MSG_ALREADY_REVIEWED = "已评论过该商家，可修改原评论";
    /** 评分非法 */
    public static final String MSG_SCORE_INVALID = "评分必须是 0.5 ~ 5 之间、且为 0.5 的整数倍";
    /** 内容非法 */
    public static final String MSG_CONTENT_INVALID = "评论内容长度需在 1 ~ 500 字之间";
    /** 图片超量 */
    public static final String MSG_IMAGE_TOO_MANY = "评论图片最多 " + IMAGE_MAX + " 张";
    /** 标签筛选超量 */
    public static final String MSG_TAG_FILTER_TOO_MANY = "标签筛选最多 " + TAG_FILTER_MAX + " 个";
    /** 商家重复 */
    public static final String MSG_MERCHANT_ALREADY_EXISTS = "该商家可能已被提交过，请勿重复添加";
    /** 状态冲突（CAS 失败） */
    public static final String MSG_STATE_CONFLICT = "状态已变更，请刷新后重试";
    /** 账号被禁用 */
    public static final String MSG_ACCOUNT_DISABLED = "账号已被禁用";

    private MerchantConstant() {
    }
}
