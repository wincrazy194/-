-- 重新设计符合实际的氢储运短途路线 GPS 报点
-- 液氢经济运输半径通常 50-200km，避免长途 BOG 损失过大

-- 先删除之前不合理的途经点
DELETE FROM biz_order_node_log WHERE id >= 100;

-- 订单1: 杭州萧山制氢厂 -> 杭州加氢站 (市内短途，约40km)
-- 路线: 萧山(120.27,30.18) -> 经滨江 -> 到西湖加氢站(120.13,30.26)
UPDATE biz_transport_order SET end_address = '杭州市西湖区加氢站', end_lng = 120.13, end_lat = 30.26 WHERE id = 1;
UPDATE biz_demand SET end_address = '杭州市西湖区加氢站', end_lng_lat = '120.13,30.26' WHERE id = 1;
INSERT INTO `biz_order_node_log` (`id`, `order_id`, `node_type`, `executor_user_id`, `location_lng_lat`, `create_time`) VALUES
(100, 1, 'ON_ROAD_REPORT', 3, '120.22,30.20', '2026-04-20 09:15:00'),
(101, 1, 'ON_ROAD_REPORT', 3, '120.18,30.23', '2026-04-20 09:35:00'),
(102, 1, 'ON_ROAD_REPORT', 3, '120.15,30.25', '2026-04-20 09:50:00');

-- 订单2: 杭州萧山 -> 绍兴柯桥加氢站 (跨市短途，约50km)
UPDATE biz_transport_order SET end_address = '绍兴市柯桥区加氢站', end_lng = 120.48, end_lat = 30.08 WHERE id = 2;
UPDATE biz_demand SET end_address = '绍兴市柯桥区加氢站', end_lng_lat = '120.48,30.08' WHERE id = 2;
INSERT INTO `biz_order_node_log` (`id`, `order_id`, `node_type`, `executor_user_id`, `location_lng_lat`, `create_time`) VALUES
(103, 2, 'ON_ROAD_REPORT', 4, '120.35,30.13', '2026-04-21 08:00:00'),
(104, 2, 'ON_ROAD_REPORT', 4, '120.42,30.10', '2026-04-21 08:30:00');

-- 订单3: 杭州萧山 -> 嘉兴港区加氢站 (长三角氢能走廊，约100km)
UPDATE biz_transport_order SET end_address = '嘉兴市港区加氢站', end_lng = 121.10, end_lat = 30.60 WHERE id = 3;
UPDATE biz_demand SET end_address = '嘉兴市港区加氢站', end_lng_lat = '121.10,30.60' WHERE id = 3;
INSERT INTO `biz_order_node_log` (`id`, `order_id`, `node_type`, `executor_user_id`, `location_lng_lat`, `create_time`) VALUES
(105, 3, 'ON_ROAD_REPORT', 3, '120.50,30.35', '2026-04-29 09:30:00'),
(106, 3, 'ON_ROAD_REPORT', 3, '120.75,30.45', '2026-04-29 11:00:00'),
(107, 3, 'ON_ROAD_REPORT', 3, '120.95,30.53', '2026-04-29 12:30:00');

-- 订单7: 广州黄埔制氢厂 -> 广州白云加氢站 (市内，约30km)
UPDATE biz_transport_order SET end_address = '广州市白云区加氢站', end_lng = 113.28, end_lat = 23.25 WHERE id = 7;
UPDATE biz_demand SET end_address = '广州市白云区加氢站', end_lng_lat = '113.28,23.25' WHERE id = 7;
INSERT INTO `biz_order_node_log` (`id`, `order_id`, `node_type`, `executor_user_id`, `location_lng_lat`, `create_time`) VALUES
(108, 7, 'ON_ROAD_REPORT', 16, '113.38,23.15', '2026-05-03 10:30:00'),
(109, 7, 'ON_ROAD_REPORT', 16, '113.33,23.20', '2026-05-03 11:30:00');

-- 订单4: 杭州萧山 -> 上海临港 (这个保留中长途，约180km，属于跨城调拨)
-- 已有起点(120.27,30.18) 终点(121.90,30.90)
INSERT INTO `biz_order_node_log` (`id`, `order_id`, `node_type`, `executor_user_id`, `location_lng_lat`, `create_time`) VALUES
(110, 4, 'ON_ROAD_REPORT', 4, '120.60,30.30', '2026-05-01 08:30:00'),
(111, 4, 'ON_ROAD_REPORT', 4, '121.00,30.50', '2026-05-01 10:00:00'),
(112, 4, 'ON_ROAD_REPORT', 4, '121.40,30.65', '2026-05-01 12:00:00'),
(113, 4, 'ON_ROAD_REPORT', 4, '121.70,30.78', '2026-05-01 13:30:00');

-- 订单5: 北京大兴 -> 天津滨海 (京津冀氢能走廊，约130km)
UPDATE biz_transport_order SET start_address = '北京大兴制氢基地', start_lng = 116.34, start_lat = 39.73 WHERE id = 5;
UPDATE biz_demand SET start_address = '北京大兴制氢基地', start_lng_lat = '116.34,39.73' WHERE id = 7;
INSERT INTO `biz_order_node_log` (`id`, `order_id`, `node_type`, `executor_user_id`, `location_lng_lat`, `create_time`) VALUES
(114, 5, 'ON_ROAD_REPORT', 12, '116.80,39.50', '2026-04-29 10:30:00'),
(115, 5, 'ON_ROAD_REPORT', 12, '117.20,39.25', '2026-04-29 12:00:00');
