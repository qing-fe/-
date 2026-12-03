-- =============================================================
-- 商家模块建表脚本 v1（一期）
-- 数据库：red-black（utf8mb4）
-- 执行前提：users 表已存在
-- 说明：管理员账号不自动创建，需手工 UPDATE users SET role=100
-- =============================================================

-- ---------------- 商家分类 ----------------
CREATE TABLE IF NOT EXISTS `category` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`       VARCHAR(50) NOT NULL COMMENT '分类名称',
    `sort_order` INT         NOT NULL DEFAULT 0 COMMENT '排序权重，越小越靠前',
    `status`     TINYINT     NOT NULL DEFAULT 1 COMMENT '0-停用 1-启用',
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME    NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_name` (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商家分类表';

-- ---------------- 标签 ----------------
CREATE TABLE IF NOT EXISTS `tag` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`       VARCHAR(30) NOT NULL COMMENT '标签名（唯一）',
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tag_name` (`name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商家标签表';

-- ---------------- 商家 ----------------
CREATE TABLE IF NOT EXISTS `merchant` (
    `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`            VARCHAR(100)  NOT NULL COMMENT '商家名称',
    `normalized_name` VARCHAR(120)  NOT NULL COMMENT '规范化名称（去空格转小写），用于重复检测',
    `category_id`     BIGINT        NOT NULL COMMENT '分类 category.id',
    `address`         VARCHAR(200)  NULL DEFAULT NULL COMMENT '地址',
    `cover_url`       VARCHAR(500)  NULL DEFAULT NULL COMMENT '封面图 URL',
    `description`     VARCHAR(1000) NULL DEFAULT NULL COMMENT '简介',
    `status`          TINYINT       NOT NULL DEFAULT 0 COMMENT '0-待审核 1-已上架 2-已驳回 3-已下架',
    `reject_reason`   VARCHAR(200)  NULL DEFAULT NULL COMMENT '驳回原因',
    `submitted_by`    BIGINT        NOT NULL COMMENT '提交人 users.id（管理员直接添加时为管理员 ID）',
    `reviewed_by`     BIGINT        NULL DEFAULT NULL COMMENT '审核人 users.id',
    `reviewed_at`     DATETIME      NULL DEFAULT NULL COMMENT '审核时间',
    `score_sum_half`  INT           NOT NULL DEFAULT 0 COMMENT '已通过评论的半星总分（0.5星=1，冗余统计，与评论同事务维护）',
    `review_count`    INT           NOT NULL DEFAULT 0 COMMENT '已通过评论数（冗余统计，与评论同事务维护）',
    `version`         INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`      DATETIME      NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted_at`      DATETIME      NULL DEFAULT NULL COMMENT '软删除时间（NULL 表示未删除）',
    PRIMARY KEY (`id`),
    KEY `idx_merchant_status_category_score` (`status`, `category_id`, `score_sum_half`),
    KEY `idx_merchant_normalized` (`normalized_name`),
    KEY `idx_merchant_submitter` (`submitted_by`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商家表';

-- ---------------- 商家-标签 关联 ----------------
CREATE TABLE IF NOT EXISTS `merchant_tag` (
    `merchant_id` BIGINT   NOT NULL COMMENT '商家 merchant.id',
    `tag_id`      BIGINT   NOT NULL COMMENT '标签 tag.id',
    `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`merchant_id`, `tag_id`),
    KEY `idx_merchant_tag_tag` (`tag_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商家标签关联表';

-- ---------------- 商家评论 ----------------
CREATE TABLE IF NOT EXISTS `merchant_review` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `merchant_id`  BIGINT       NOT NULL COMMENT '商家 merchant.id',
    `user_id`      BIGINT       NOT NULL COMMENT '评论人 users.id',
    `score_half`   TINYINT      NOT NULL COMMENT '半星评分：1=0.5星 … 10=5星',
    `content`      VARCHAR(500) NOT NULL COMMENT '评论内容（1~500 字）',
    `like_count`   INT          NOT NULL DEFAULT 0 COMMENT '点赞数（冗余，随点赞/取消原子增减）',
    `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '0-待审核 1-已通过 2-已驳回 3-已隐藏',
    `reject_reason` VARCHAR(200) NULL DEFAULT NULL COMMENT '驳回原因（用户可见）',
    `reviewed_by`  BIGINT       NULL DEFAULT NULL COMMENT '审核人 users.id',
    `reviewed_at`  DATETIME     NULL DEFAULT NULL COMMENT '审核时间',
    `version`      INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`   DATETIME     NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_review_merchant_user` (`merchant_id`, `user_id`),
    KEY `idx_review_merchant_status` (`merchant_id`, `status`),
    KEY `idx_review_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商家评论表（一人一商家一条，物理删除）';

-- ---------------- 评论图片 ----------------
CREATE TABLE IF NOT EXISTS `review_image` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `review_id`  BIGINT       NOT NULL COMMENT '评论 merchant_review.id',
    `url`        VARCHAR(500) NOT NULL COMMENT '图片 URL',
    `sort_order` TINYINT      NOT NULL DEFAULT 0 COMMENT '展示顺序',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_image_review` (`review_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评论图片表';

-- ---------------- 评论点赞 ----------------
CREATE TABLE IF NOT EXISTS `review_like` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `review_id`  BIGINT   NOT NULL COMMENT '评论 merchant_review.id',
    `user_id`    BIGINT   NOT NULL COMMENT '点赞人 users.id',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_like_review_user` (`review_id`, `user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评论点赞表（唯一索引防重复点赞，取消为物理删除）';

-- ---------------- 评论回复 ----------------
CREATE TABLE IF NOT EXISTS `review_reply` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `review_id`        BIGINT       NOT NULL COMMENT '挂在哪条评论下 merchant_review.id',
    `parent_id`        BIGINT       NULL DEFAULT NULL COMMENT '回复哪条回复 review_reply.id；NULL=直接回复评论',
    `user_id`          BIGINT       NOT NULL COMMENT '回复人 users.id',
    `reply_to_user_id` BIGINT       NULL DEFAULT NULL COMMENT '回复给谁 users.id（展示 @xxx）',
    `content`          VARCHAR(500) NOT NULL COMMENT '回复内容（1~500 字）',
    `deleted_at`       DATETIME     NULL DEFAULT NULL COMMENT '软删除时间（NULL 表示未删除）',
    `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_reply_review` (`review_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评论回复表（无唯一索引，支持软删除）';

-- ---------------- 种子数据 ----------------
INSERT INTO `category` (`name`, `sort_order`) VALUES
    ('餐饮美食', 1),
    ('超市便利', 2),
    ('文印数码', 3),
    ('休闲娱乐', 4),
    ('生活服务', 5),
    ('其他', 99);

INSERT INTO `tag` (`name`) VALUES
    ('好吃'), ('实惠'), ('分量足'), ('环境好'),
    ('出餐快'), ('服务热情'), ('回头客多');
