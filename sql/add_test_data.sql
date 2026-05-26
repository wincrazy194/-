-- ============================================
-- 华东氢能物流(tenant_id=1) 补充测试数据
-- ============================================

-- 1. 补充订单（覆盖各状态）
INSERT INTO biz_transport_order (tenant_id, demand_id, order_no, display_no, cargo_desc, goods_type, start_address, end_address, start_lng, start_lat, end_lng, end_lat, cargo_weight, driver_user_id, driver_name, vehicle_id, plate_no, state_machine, total_fee, create_time, update_time, del_flag) VALUES
-- 待装货（2条）
(1, 1, '20260514100001234567', 'HY-10010', '液氢 600kg 杭州→上海浦东', '液氢', '杭州市萧山区化工园区', '上海市浦东新区临港大道', 120.27, 30.18, 121.90, 30.90, 600, 3, '赵师傅', 1, '沪A·H2001', 'DISPATCHED', 4500, NOW(), NOW(), 0),
(1, 1, '20260514100002987654', 'HY-10011', '高压气氢 300kg 杭州→苏州', '高压气氢', '杭州市萧山区化工园区', '苏州市工业园区星港街', 120.27, 30.18, 120.67, 31.32, 300, 4, '钱师傅', 3, '沪A·H2003', 'DISPATCHED', 2800, NOW(), NOW(), 0),
-- 装货中（1条）
(1, 1, '20260514100003654321', 'HY-10012', '液氢 400kg 杭州→宁波', '液氢', '杭州市萧山区化工园区', '宁波市北仑区港口', 120.27, 30.18, 121.85, 29.85, 400, 3, '赵师傅', 1, '沪A·H2001', 'LOADING', 3200, DATE_ADD(NOW(), INTERVAL -2 HOUR), NOW(), 0),
-- 运输中（2条）
(1, 1, '20260514100004210987', 'HY-10013', '液氢 1000kg 上海→南京', '液氢', '上海市嘉定区氢能产业园', '南京市浦口区浦滨路', 121.18, 31.29, 118.65, 32.06, 1000, 4, '钱师傅', 2, '沪A·H2002', 'ON_WAY', 6500, DATE_ADD(NOW(), INTERVAL -5 HOUR), NOW(), 0),
(1, 1, '20260514100005345678', 'HY-10014', '高压气氢 200kg 苏州→无锡', '高压气氢', '苏州市工业园区星港街', '无锡市锡山区东亭', 120.67, 31.32, 120.35, 31.59, 200, 3, '赵师傅', 3, '沪A·H2003', 'ON_WAY', 1800, DATE_ADD(NOW(), INTERVAL -8 HOUR), NOW(), 0),
-- 待卸货（2条）
(1, 1, '20260514100006789012', 'HY-10015', '液氢 500kg 杭州→嘉兴', '液氢', '杭州市萧山区化工园区', '嘉兴市南湖区中环南路', 120.27, 30.18, 120.75, 30.76, 500, 4, '钱师傅', 1, '沪A·H2001', 'UNLOADING', 3800, DATE_ADD(NOW(), INTERVAL -10 HOUR), NOW(), 0),
(1, 1, '20260514100007456789', 'HY-10016', '液氢 350kg 杭州→湖州', '液氢', '杭州市萧山区化工园区', '湖州市吴兴区南街', 120.27, 30.18, 120.10, 30.87, 350, 3, '赵师傅', 2, '沪A·H2002', 'UNLOADING', 2900, DATE_ADD(NOW(), INTERVAL -12 HOUR), NOW(), 0);

-- 2. 补充告警（各种类型，有的待处理有的已处理）
INSERT INTO biz_alarm (tenant_id, order_id, vehicle_id, alarm_type, alarm_level, alarm_content, alarm_value, threshold_value, location, status, handler_remark, handler_user_id, handle_time, create_time, update_time, del_flag) VALUES
-- 待处理
(1, NULL, 1, 'PRESSURE', 2, '沪A·H2001 储罐压力骤升至 1.42MPa，超过安全阈值 1.20MPa', 1.42, 1.20, 'G60沪昆高速 嘉兴段', 0, NULL, NULL, NULL, DATE_ADD(NOW(), INTERVAL -15 MINUTE), NOW(), 0),
(1, NULL, 2, 'BOG', 2, '沪A·H2002 储罐BOG蒸发率突增至 0.58%/h，超过高风险阈值', 0.58, 0.50, 'G15沈海高速 南通段', 0, NULL, NULL, NULL, DATE_ADD(NOW(), INTERVAL -30 MINUTE), NOW(), 0),
(1, NULL, 3, 'TEMP', 1, '沪A·H2003 罐温偏高 -148°C，接近告警阈值 -150°C', -148.00, -150.00, 'G2京沪高速 无锡段', 0, NULL, NULL, NULL, DATE_ADD(NOW(), INTERVAL -1 HOUR), NOW(), 0),
(1, NULL, 1, 'SPEED', 1, '沪A·H2001 超速行驶 88km/h，路段限速 80km/h', 88.00, 80.00, 'G50沪渝高速 湖州段', 0, NULL, NULL, NULL, DATE_ADD(NOW(), INTERVAL -2 HOUR), NOW(), 0),
(1, NULL, 4, 'GPS_DEVIATION', 1, '沪A·H2004 偏离规划路线超过 800m', 800.00, 500.00, '浙江省杭州市余杭区', 0, NULL, NULL, NULL, DATE_ADD(NOW(), INTERVAL -3 HOUR), NOW(), 0),
-- 已处理
(1, NULL, 2, 'BOG', 1, '沪A·H2002 储罐BOG蒸发率偏高 0.42%/h', 0.42, 0.30, '上海市嘉定区安亭', 1, '已开启再液化系统', 1, DATE_ADD(NOW(), INTERVAL -1 HOUR), DATE_ADD(NOW(), INTERVAL -3 HOUR), NOW(), 0),
(1, NULL, 3, 'PRESSURE', 2, '沪A·H2003 储罐压力 42.5MPa，接近设计上限 45MPa', 42.50, 45.00, '江苏省苏州市昆山', 1, '已安排就近泄压', 1, DATE_ADD(NOW(), INTERVAL -30 MINUTE), DATE_ADD(NOW(), INTERVAL -6 HOUR), NOW(), 0),
-- 已忽略
(1, NULL, 1, 'OTHER', 0, '沪A·H2001 胎压传感器电池电量低', NULL, NULL, '浙江省杭州市萧山区', 2, '不影响运输安全', 2, DATE_ADD(NOW(), INTERVAL -1 HOUR), DATE_ADD(NOW(), INTERVAL -8 HOUR), NOW(), 0);

-- 3. 补充需求单（市场大厅数据）
INSERT INTO biz_demand (tenant_id, demand_no, goods_type, quantity, start_address, start_lng_lat, end_address, end_lng_lat, expect_time_start, expect_time_end, bidding_type, budget_amount, demand_mode, status, create_time, update_time) VALUES
(2, CONCAT('DEM-', DATE_FORMAT(NOW(),'%Y%m%d'), '-0008'), '液氢', 700, '杭州市萧山区化工园区', '120.27,30.18', '上海市嘉定区氢能产业园', '121.18,31.29', DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY), 1, 12000, 1, 1, NOW(), NOW()),
(2, CONCAT('DEM-', DATE_FORMAT(NOW(),'%Y%m%d'), '-0009'), '高压气氢', 250, '杭州市萧山区化工园区', '120.27,30.18', '无锡市新吴区', '120.35,31.50', DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY), 2, 6500, 1, 0, NOW(), NOW()),
(2, CONCAT('DEM-', DATE_FORMAT(NOW(),'%Y%m%d'), '-0010'), '液氢', 900, '杭州市萧山区化工园区', '120.27,30.18', '南京市浦口区', '118.65,32.06', DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 3 DAY), 1, 15000, 1, 0, DATE_ADD(NOW(), INTERVAL -1 HOUR), NOW());

-- 4. 补充人员资质证书
INSERT INTO biz_person_credential (tenant_id, user_id, cert_type, cert_no, cert_url, issue_date, expire_date, status, create_time, update_time) VALUES
(1, 3, '危险品运输从业资格证', 'WXP-2026-0001', '/uploads/tenant_1/cert_wxp_001.pdf', '2025-06-01', '2026-06-01', 1, NOW(), NOW()),
(1, 3, '驾驶证A2', 'DL-2026-0001', '/uploads/tenant_1/cert_dl_001.pdf', '2024-03-15', '2030-03-15', 1, NOW(), NOW()),
(1, 4, '危险品运输从业资格证', 'WXP-2026-0002', '/uploads/tenant_1/cert_wxp_002.pdf', '2025-08-15', '2026-08-15', 1, NOW(), NOW()),
(1, 5, '安全管理人员证', 'SM-2026-0001', '/uploads/tenant_1/cert_sm_001.pdf', '2025-01-01', '2026-07-01', 1, NOW(), NOW());

-- 5. 补充租户资质
INSERT INTO biz_tenant_qualification (tenant_id, cert_type, cert_url, issue_date, expire_date, status, create_time, update_time) VALUES
(1, '危险化学品经营许可证', '/uploads/tenant_1/qual_hx_001.pdf', '2025-01-01', '2026-07-01', 1, NOW(), NOW()),
(1, '道路运输经营许可证', '/uploads/tenant_1/qual_dl_001.pdf', '2025-03-01', '2027-03-01', 1, NOW(), NOW()),
(1, '安全生产许可证', '/uploads/tenant_1/qual_aq_001.pdf', '2024-12-01', '2026-06-01', 1, NOW(), NOW());
