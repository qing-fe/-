-- =============================================================
-- 商家模块迁移脚本 v2b：v2 索引段补执行
-- 数据库：red-black（utf8mb4）
-- 日期：2026-12-07
-- 背景：v2 初次部署时只执行了第 1~3 段（加列 / 建表），
--       末尾第 4 段“游标分页索引优化”未执行——补索引前库中仅有
--       v1 的 idx_merchant_status_category_score 等索引，默认排序
--       （无分类筛选）与商家评论列表均无可用排序索引。
--       本脚本按幂等方式补齐该段，内容与 v2 第 4 段完全一致。
-- 幂等：可重复执行。MySQL 8 不支持 ADD INDEX IF NOT EXISTS，
--       用 information_schema 检查 + PREPARE 模拟；
--       已手工补过索引的库重跑会逐条 skip，无副作用。
-- 注意：执行前需在客户端选中 red-black 库（脚本用 DATABASE() 判断）。
--       管理员评论列表专用索引（idx_review_status_created_id）不在本段，
--       见 migration-v3.sql。
-- =============================================================

-- 1. 商家列表：status + score_sum_half + id（默认 avgScore 排序的游标分页下推）
SET @idx := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'merchant'
      AND index_name = 'idx_merchant_status_score_id');
SET @sql := IF(@idx = 0,
    'ALTER TABLE `merchant` ADD KEY `idx_merchant_status_score_id` (`status`, `score_sum_half`, `id`)',
    'SELECT ''skip: idx_merchant_status_score_id already exists'' AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 商家列表：status + review_count + id（按评论数排序的游标分页下推）
SET @idx := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'merchant'
      AND index_name = 'idx_merchant_status_review_id');
SET @sql := IF(@idx = 0,
    'ALTER TABLE `merchant` ADD KEY `idx_merchant_status_review_id` (`status`, `review_count`, `id`)',
    'SELECT ''skip: idx_merchant_status_review_id already exists'' AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 商家列表：status + created_at + id（按创建时间排序的游标分页下推）
SET @idx := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'merchant'
      AND index_name = 'idx_merchant_status_created_id');
SET @sql := IF(@idx = 0,
    'ALTER TABLE `merchant` ADD KEY `idx_merchant_status_created_id` (`status`, `created_at`, `id`)',
    'SELECT ''skip: idx_merchant_status_created_id already exists'' AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4. 学生侧评论列表：merchant_id + status + created_at + id
--    （商家详情页刷评论，本项目最高频查询路径）
SET @idx := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'merchant_review'
      AND index_name = 'idx_review_merchant_status_created_id');
SET @sql := IF(@idx = 0,
    'ALTER TABLE `merchant_review` ADD KEY `idx_review_merchant_status_created_id` (`merchant_id`, `status`, `created_at`, `id`)',
    'SELECT ''skip: idx_review_merchant_status_created_id already exists'' AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 5. 验证：执行后查看两张表的索引
-- SHOW INDEX FROM merchant;
-- SHOW INDEX FROM merchant_review;
-- 商家列表默认排序应命中 idx_merchant_status_score_id（数据上量后）：
-- EXPLAIN SELECT * FROM merchant
--     WHERE status = 1
--       AND (score_sum_half < 8 OR (score_sum_half = 8 AND id < 100))
--     ORDER BY score_sum_half DESC, id DESC LIMIT 11;
-- 学生侧评论列表应命中 idx_review_merchant_status_created_id：
-- EXPLAIN SELECT * FROM merchant_review
--     WHERE merchant_id = 1 AND status = 1
--       AND (created_at < '2026-12-01 00:00:00'
--            OR (created_at = '2026-12-01 00:00:00' AND id < 100))
--     ORDER BY created_at DESC, id DESC LIMIT 11;
