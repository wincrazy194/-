-- 订单表补充缺失字段（货物类型、起止地址、经纬度、车牌、驾驶员姓名、逻辑删除）
ALTER TABLE biz_transport_order
  ADD COLUMN goods_type VARCHAR(32) DEFAULT NULL COMMENT '货物类型' AFTER cargo_desc,
  ADD COLUMN start_address VARCHAR(256) DEFAULT NULL COMMENT '提货地' AFTER goods_type,
  ADD COLUMN end_address VARCHAR(256) DEFAULT NULL COMMENT '卸货地' AFTER start_address,
  ADD COLUMN start_lng DECIMAL(10,6) DEFAULT NULL COMMENT '起点经度' AFTER end_address,
  ADD COLUMN start_lat DECIMAL(10,6) DEFAULT NULL COMMENT '起点纬度' AFTER start_lng,
  ADD COLUMN end_lng DECIMAL(10,6) DEFAULT NULL COMMENT '终点经度' AFTER start_lat,
  ADD COLUMN end_lat DECIMAL(10,6) DEFAULT NULL COMMENT '终点纬度' AFTER end_lng,
  ADD COLUMN plate_no VARCHAR(32) DEFAULT NULL COMMENT '车牌号' AFTER vehicle_id,
  ADD COLUMN driver_name VARCHAR(64) DEFAULT NULL COMMENT '驾驶员姓名' AFTER driver_user_id,
  ADD COLUMN del_flag TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除' AFTER update_time;
