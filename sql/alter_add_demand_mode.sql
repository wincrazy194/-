-- ==========================================
-- 储运一体模式支持：biz_demand 表新增字段
-- 执行时间：2026-04-22
-- ==========================================

ALTER TABLE `biz_demand`
ADD COLUMN `demand_mode` tinyint NOT NULL DEFAULT 1 COMMENT '需求模式: 1=市场大厅(储运分离) 2=内部派发(储运一体)'
AFTER `budget_amount`;

-- 历史数据全部默认为市场模式
UPDATE `biz_demand` SET `demand_mode` = 1 WHERE `demand_mode` IS NULL;
