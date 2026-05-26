-- 给 biz_tank 表添加实时传感器字段（数字孪生视图）
-- current_pressure 已存在，只添加其余字段
ALTER TABLE biz_tank
  ADD COLUMN current_temperature DECIMAL(10,2) DEFAULT NULL COMMENT '当前温度(℃)',
  ADD COLUMN current_liquid_level DECIMAL(5,2) DEFAULT NULL COMMENT '当前液位(%)',
  ADD COLUMN bog_rate DECIMAL(10,4) DEFAULT NULL COMMENT 'BOG蒸发率(%/h)',
  ADD COLUMN h2_concentration DECIMAL(10,2) DEFAULT NULL COMMENT 'H₂浓度(ppm)',
  ADD COLUMN sensor_status TINYINT NOT NULL DEFAULT 1 COMMENT '传感器状态: 0离线 1正常 2异常 3维护中';
