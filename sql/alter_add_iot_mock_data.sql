-- IoT 模拟数据：设备会话 + 储罐传感器映射 + 初始传感器读数

-- 1. IoT 设备会话（每个储罐对应一个设备）
INSERT INTO `iot_device_session` (`device_id`, `tenant_id`, `device_type`, `online_status`, `channel_info`, `last_heartbeat`, `connect_time`, `create_time`) VALUES
('13800001001', 1, 'TANK_SENSOR', 1, 'TCP-1001', NOW(), NOW(), NOW()),
('13800001002', 1, 'TANK_SENSOR', 1, 'TCP-1002', NOW(), NOW(), NOW()),
('13800001003', 1, 'TANK_SENSOR', 1, 'TCP-1003', NOW(), NOW(), NOW()),
('13800001004', 1, 'TANK_SENSOR', 1, 'TCP-1004', NOW(), NOW(), NOW()),
('13800002005', 2, 'TANK_SENSOR', 1, 'TCP-1005', NOW(), NOW(), NOW()),
('13800002006', 2, 'TANK_SENSOR', 1, 'TCP-1006', NOW(), NOW(), NOW()),
('13800003007', 3, 'TANK_SENSOR', 1, 'TCP-1007', NOW(), NOW(), NOW()),
('13800004008', 4, 'TANK_SENSOR', 1, 'TCP-1008', NOW(), NOW(), NOW());

-- 2. 储罐-传感器映射（每个储罐关联5种传感器类型）
INSERT INTO `biz_tank_sensor` (`tank_id`, `tenant_id`, `sensor_type`, `sensor_id`, `status`, `create_time`)
SELECT t.id, t.tenant_id, 'PRESSURE', CONCAT('PR-', t.id, '-', FLOOR(RAND()*1000)), 1, NOW() FROM biz_tank t WHERE t.del_flag = 0;

INSERT INTO `biz_tank_sensor` (`tank_id`, `tenant_id`, `sensor_type`, `sensor_id`, `status`, `create_time`)
SELECT t.id, t.tenant_id, 'TEMPERATURE', CONCAT('TP-', t.id, '-', FLOOR(RAND()*1000)), 1, NOW() FROM biz_tank t WHERE t.del_flag = 0;

INSERT INTO `biz_tank_sensor` (`tank_id`, `tenant_id`, `sensor_type`, `sensor_id`, `status`, `create_time`)
SELECT t.id, t.tenant_id, 'LIQUID_LEVEL', CONCAT('LL-', t.id, '-', FLOOR(RAND()*1000)), 1, NOW() FROM biz_tank t WHERE t.del_flag = 0;

INSERT INTO `biz_tank_sensor` (`tank_id`, `tenant_id`, `sensor_type`, `sensor_id`, `status`, `create_time`)
SELECT t.id, t.tenant_id, 'BOG_RATE', CONCAT('BG-', t.id, '-', FLOOR(RAND()*1000)), 1, NOW() FROM biz_tank t WHERE t.del_flag = 0;

INSERT INTO `biz_tank_sensor` (`tank_id`, `tenant_id`, `sensor_type`, `sensor_id`, `status`, `create_time`)
SELECT t.id, t.tenant_id, 'H2_CONCENTRATION', CONCAT('H2-', t.id, '-', FLOOR(RAND()*1000)), 1, NOW() FROM biz_tank t WHERE t.del_flag = 0;

-- 3. 初始化储罐传感器实时读数（按 ID 设置合理初始值）
-- ID 1-4 液氢储罐: ~1.0 MPa, -180°C
-- ID 5-8 高压气氢储罐: ~28.5 MPa, 25°C

UPDATE biz_tank SET
  current_pressure = 1.05, current_temperature = -180.5, current_liquid_level = 72.0,
  bog_rate = 0.32, h2_concentration = 0.5, sensor_status = 1
WHERE id = 1;

UPDATE biz_tank SET
  current_pressure = 1.35, current_temperature = -155.0, current_liquid_level = 45.0,
  bog_rate = 0.55, h2_concentration = 0.8, sensor_status = 1
WHERE id = 2;

UPDATE biz_tank SET
  current_pressure = 0.98, current_temperature = -185.0, current_liquid_level = 60.0,
  bog_rate = 0.28, h2_concentration = 0.3, sensor_status = 1
WHERE id = 3;

UPDATE biz_tank SET
  current_pressure = 1.10, current_temperature = -175.0, current_liquid_level = 80.0,
  bog_rate = 0.35, h2_concentration = 0.6, sensor_status = 1
WHERE id = 4;

UPDATE biz_tank SET
  current_pressure = 28.5, current_temperature = 25.0, current_liquid_level = 65.0,
  bog_rate = 0.08, h2_concentration = 1.2, sensor_status = 1
WHERE id = 5;

UPDATE biz_tank SET
  current_pressure = 27.8, current_temperature = 28.0, current_liquid_level = 70.0,
  bog_rate = 0.06, h2_concentration = 0.9, sensor_status = 1
WHERE id = 6;

UPDATE biz_tank SET
  current_pressure = 30.2, current_temperature = 22.0, current_liquid_level = 55.0,
  bog_rate = 0.10, h2_concentration = 1.5, sensor_status = 1
WHERE id = 7;

UPDATE biz_tank SET
  current_pressure = 26.0, current_temperature = 30.0, current_liquid_level = 75.0,
  bog_rate = 0.07, h2_concentration = 1.0, sensor_status = 1
WHERE id = 8;
