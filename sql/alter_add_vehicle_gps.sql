-- ===========================================================================
-- 为 biz_vehicle 表添加 GPS 相关字段
-- 在 Navicat 的"查询"窗口中直接运行即可
-- ===========================================================================

ALTER TABLE `biz_vehicle` ADD COLUMN `lng` DECIMAL(10, 4) DEFAULT NULL COMMENT '实时GPS经度';
ALTER TABLE `biz_vehicle` ADD COLUMN `lat` DECIMAL(10, 4) DEFAULT NULL COMMENT '实时GPS纬度';
ALTER TABLE `biz_vehicle` ADD COLUMN `speed` DECIMAL(10, 2) DEFAULT NULL COMMENT '实时速度(km/h)';
ALTER TABLE `biz_vehicle` ADD COLUMN `current_address` VARCHAR(255) DEFAULT NULL COMMENT '当前地址';
