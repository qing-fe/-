-- =============================================================
-- 商家模块迁移脚本 v2：评论点赞 + 评论回复
-- 数据库：red-black（utf8mb4）
-- 执行前提：v1 的 merchant_review、review_image 表已存在
-- 说明：
--   1. 为 merchant_review 增加点赞数冗余字段 like_count；
--   2. 新增评论点赞表 review_like（唯一索引防重复点赞，取消为物理删除）；
--   3. 新增评论回复表 review_reply（无唯一索引，支持软删除）。
-- 注意：本脚本只执行一次；重复执行时 ALTER 会因字段已存在而报错，可忽略。
-- 补记（2026-12-07）：本脚本初次部署时只执行了第 1~3 段（加列/建表），
--   第 4 段“游标分页索引优化”未执行；该段已由 migration-v2b.sql 幂等补齐。
--   新环境按 v1 → v2 → v2b → v3 顺序执行即可（v2b、v3 均可重复执行，
--   已存在的索引自动 skip）。
-- =============================================================

-- 1. 评论表增加点赞数冗余字段
ALTER TABLE `merchant_review`
    ADD COLUMN `like_count` INT NOT NULL DEFAULT 0 COMMENT '点赞数（冗余，随点赞/取消原子增减）' AFTER `content`;

-- 2. 评论点赞表
CREATE TABLE IF NOT EXISTS `review_like` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    `review_id`  BIGINT   NOT NULL COMMENT '评论 merchant_review.id',
    `user_id`    BIGINT   NOT NULL COMMENT '点赞人 users.id',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_like_review_user` (`review_id`, `user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评论点赞表（唯一索引防重复点赞，取消为物理删除）';

-- 3. 评论回复表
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

-- 4. 游标分页索引优化
-- 商家列表：status + score_sum_half + id（支持游标分页下推）
ALTER TABLE `merchant`
    ADD KEY `idx_merchant_status_score_id` (`status`, `score_sum_half`, `id`);

-- 商家列表：status + review_count + id（支持按评论数排序的游标分页）
ALTER TABLE `merchant`
    ADD KEY `idx_merchant_status_review_id` (`status`, `review_count`, `id`);

-- 商家列表：status + created_at + id（支持按创建时间排序的游标分页）
ALTER TABLE `merchant`
    ADD KEY `idx_merchant_status_created_id` (`status`, `created_at`, `id`);

-- 评论列表：merchant_id + status + created_at + id（支持商家下评论的游标分页）
ALTER TABLE `merchant_review`
    ADD KEY `idx_review_merchant_status_created_id` (`merchant_id`, `status`, `created_at`, `id`);
