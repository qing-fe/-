-- =============================================================
-- 商家模块迁移脚本 v3：SQL 审查修复
-- 数据库：red-black（utf8mb4）
-- 执行前提：v1、v2 已执行
-- 日期：2026-12-07
-- 背景（SQL 审查结论）：
--   1. 管理员评论列表（/api/qing/admin/reviews）按 status 过滤 +
--      created_at 游标分页；v2 加的 (merchant_id, status, created_at, id)
--      打头列 merchant_id 不在该查询的过滤条件中，用不上，导致
--      每翻一页都全表扫 + filesort。本脚本补 (status, created_at, id)。
--   2. v1 的 idx_review_merchant_status (merchant_id, status) 已被
--      v2 的 (merchant_id, status, created_at, id) 完全覆盖，删除以减写放大。
-- 幂等：可重复执行。MySQL 8 不支持 ADD/DROP INDEX IF [NOT] EXISTS，
--       用 information_schema 检查 + PREPARE 模拟；已应用过半程的库
--       （新索引在、旧索引未删）直接重跑本脚本即可补完。
-- 注意：执行前需在客户端选中 red-black 库（脚本用 DATABASE() 判断）。
-- =============================================================

-- 1. 管理员评论列表：status + created_at + id（游标分页下推，审核队列核心路径）
SET @idx := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'merchant_review'
      AND index_name = 'idx_review_status_created_id');
SET @sql := IF(@idx = 0,
    'ALTER TABLE `merchant_review` ADD KEY `idx_review_status_created_id` (`status`, `created_at`, `id`)',
    'SELECT ''skip: idx_review_status_created_id already exists'' AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 删除冗余索引：前两列被 v2 复合索引完全覆盖
--    注意：MySQL 的 DROP 语法只认 DROP INDEX（ADD 才有 KEY/INDEX 两种写法）
SET @idx := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'merchant_review'
      AND index_name = 'idx_review_merchant_status');
SET @sql := IF(@idx > 0,
    'ALTER TABLE `merchant_review` DROP INDEX `idx_review_merchant_status`',
    'SELECT ''skip: idx_review_merchant_status already dropped'' AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3. 验证：执行后查看 merchant_review 的索引
-- SHOW INDEX FROM merchant_review;
-- 管理员评论列表应命中 idx_review_status_created_id，不再 Using filesort：
-- EXPLAIN SELECT * FROM merchant_review
--     WHERE status = 0 AND (created_at < '2026-12-01 00:00:00'
--         OR (created_at = '2026-12-01 00:00:00' AND id < 100))
--     ORDER BY created_at DESC, id DESC LIMIT 11;
