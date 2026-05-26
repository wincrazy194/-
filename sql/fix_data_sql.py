"""Fix data.sql: correct tenant names, roles, user_role assignments, add E2E test data.
Also fix biz_notification_record INSERTs missing tenant_id."""
import re

path = 'hydro-platform/hydro-application/src/main/resources/data.sql'
with open(path, 'r', encoding='utf-8') as f:
    data = f.read()

# 0. Fix biz_notification_record: add NULL tenant_id after first value
data = re.sub(
    r'INSERT INTO `biz_notification_record` VALUES \((\d+), ',
    r'INSERT INTO `biz_notification_record` VALUES (\1, NULL, ',
    data
)

# 1. Fix tenant names and types
data = data.replace(
    "(3, '安全监管中心', '91110000MA01ABCD3E', 'REGULATOR'",
    "(3, '京津冀储运一体化', '91110000MA01ABCD3E', 'INTEGRATED'"
)
data = data.replace(
    "(4, '京津冀储运一体化', '91440000MA5CDEFG4H', 'INTEGRATED'",
    "(4, '华南新能源运输', '91440000MA5CDEFG4H', 'INTEGRATED'"
)
data = data.replace(
    "(5, '华南新能源运输', '91000000MA00PLATFORM', 'INTEGRATED'",
    "(5, '平台运营方', '91000000MA00PLATFORM', 'PLATFORM'"
)

# 2. Fix sys_role: replace the block
role_start = data.find('INSERT INTO `sys_role`')
role_end = data.find('INSERT INTO `sys_tenant`', role_start)
assert role_start > 0 and role_end > 0, f'role block not found: start={role_start}, end={role_end}'
old_roles = data[role_start:role_end]

new_roles = """INSERT INTO `sys_role` VALUES (1, 1, '系统管理员', 'ADMIN', 1, '2026-04-24 14:47:50', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (2, 1, '调度员', 'DISPATCHER', 1, '2026-04-24 14:47:50', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (3, 1, '驾驶员', 'DRIVER', 1, '2026-04-24 14:47:50', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (4, 2, '系统管理员', 'ADMIN', 1, '2026-04-24 14:47:50', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (5, 2, '调度员', 'DISPATCHER', 1, '2026-04-24 14:47:50', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (6, 5, '平台运营官', 'SUPER_ADMIN', 1, '2026-04-24 16:00:49', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (7, 2, '驾驶员', 'DRIVER', 1, '2026-04-24 16:00:49', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (8, 3, '系统管理员', 'ADMIN', 1, '2026-04-24 16:00:49', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (9, 2, '仓储管理员', 'STORAGE_ADMIN', 1, '2026-04-24 16:00:49', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (10, 4, '系统管理员', 'ADMIN', 1, '2026-04-24 16:00:49', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (11, 3, '调度员', 'DISPATCHER', 1, '2026-04-24 16:00:49', '2026-05-13 14:30:27', 0);
INSERT INTO `sys_role` VALUES (12, 5, '平台运营官', 'SUPER_ADMIN', 1, '2026-04-24 16:00:49', '2026-04-24 16:00:49', 0);
INSERT INTO `sys_role` VALUES (13, 5, '平台运营官', 'SUPER_ADMIN', 1, '2026-04-24 16:00:49', '2026-04-24 16:00:49', 0);
INSERT INTO `sys_role` VALUES (14, 1, '平台运营官', 'SUPER_ADMIN', 1, '2026-05-06 10:49:16', '2026-05-06 10:49:16', 0);
INSERT INTO `sys_role` VALUES (15, 1, '仓储管理员', 'STORAGE_ADMIN', 1, '2026-05-06 10:49:16', '2026-05-06 10:49:16', 0);
INSERT INTO `sys_role` VALUES (16, 1, '加氢站操作员', 'STATION_OPERATOR', 1, '2026-06-01 10:00:00', '2026-06-01 10:00:00', 0);
INSERT INTO `sys_role` VALUES (17, 3, '驾驶员', 'DRIVER', 1, '2026-04-24 16:00:49', '2026-04-24 16:00:49', 0);
INSERT INTO `sys_role` VALUES (18, 3, '仓储管理员', 'STORAGE_ADMIN', 1, '2026-04-24 16:00:49', '2026-04-24 16:00:49', 0);
INSERT INTO `sys_role` VALUES (19, 4, '驾驶员', 'DRIVER', 1, '2026-04-24 16:00:49', '2026-04-24 16:00:49', 0);
INSERT INTO `sys_role` VALUES (20, 4, '仓储管理员', 'STORAGE_ADMIN', 1, '2026-04-24 16:00:49', '2026-04-24 16:00:49', 0);
INSERT INTO `sys_role` VALUES (21, 11, '管理员', 'ADMIN', 1, '2026-06-01 10:00:00', '2026-06-01 10:00:00', 0);
INSERT INTO `sys_role` VALUES (22, 12, '管理员', 'ADMIN', 1, '2026-06-01 10:00:00', '2026-06-01 10:00:00', 0);
"""

data = data.replace(old_roles, new_roles)

# 3. Fix sys_user_role block
ur_start = data.find('INSERT INTO `sys_user_role`')
# Find end of user_role block (next empty line or end of file)
# Find the last consecutive INSERT INTO sys_user_role line
lines = data[ur_start:].split('\n')
ur_lines = []
for i, line in enumerate(lines):
    if line.startswith('INSERT INTO `sys_user_role`'):
        ur_lines.append(line)
    elif ur_lines and not line.startswith('INSERT INTO `sys_user_role`'):
        break
old_ur = '\n'.join(ur_lines)

new_ur = """INSERT INTO `sys_user_role` VALUES (1, 1, 1, '2026-04-29 09:06:43');
INSERT INTO `sys_user_role` VALUES (2, 2, 2, '2026-04-29 09:06:43');
INSERT INTO `sys_user_role` VALUES (3, 3, 3, '2026-04-29 09:06:43');
INSERT INTO `sys_user_role` VALUES (4, 4, 3, '2026-04-29 09:06:43');
INSERT INTO `sys_user_role` VALUES (5, 5, 15, '2026-04-29 09:06:43');
INSERT INTO `sys_user_role` VALUES (6, 6, 4, '2026-05-06 09:50:14');
INSERT INTO `sys_user_role` VALUES (7, 7, 5, '2026-05-06 09:50:14');
INSERT INTO `sys_user_role` VALUES (8, 8, 7, '2026-05-07 10:06:44');
INSERT INTO `sys_user_role` VALUES (9, 9, 9, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (10, 10, 8, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (11, 11, 11, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (12, 12, 17, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (13, 13, 17, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (14, 14, 18, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (15, 15, 10, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (16, 16, 19, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (17, 17, 20, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (18, 18, 12, '2026-05-12 10:27:27');
INSERT INTO `sys_user_role` VALUES (114, 19, 12, '2026-05-06 10:50:00');
INSERT INTO `sys_user_role` VALUES (115, 20, 15, '2026-05-06 10:50:00');
INSERT INTO `sys_user_role` VALUES (116, 25, 16, '2026-06-01 10:00:00');"""

data = data.replace(old_ur, new_ur)

# 4. Add E2E test data at end
e2e = """

-- ============================================================
-- E2E 测试数据 (Tenant 11-12, users, vehicles, tanks, orders)
-- ============================================================
INSERT INTO `sys_tenant` VALUES (11, 'E2E测试企业', '91310000TEST011', 'INTEGRATED', '测试员', '13900000001', NULL, 1, 1, NULL, NULL, NULL, NOW(), NOW(), 0);
INSERT INTO `sys_tenant` VALUES (12, 'E2E测试承运商', '91310000TEST012', 'INTEGRATED', '承运测试', '13900000002', NULL, 1, 1, NULL, NULL, NULL, NOW(), NOW(), 0);

INSERT INTO `sys_user` VALUES (26, 11, 'test01', '$2a$10$2iDziOJifFBiSCGyJaber.beEA5.YODEfwYoDDo5ekR4R3.ggmsQK', '测试账号', '13912345678', NULL, 1, NOW(), NOW(), 0, 1);
INSERT INTO `sys_user` VALUES (27, 12, 'e2euser01', '$2a$10$2iDziOJifFBiSCGyJaber.beEA5.YODEfwYoDDo5ekR4R3.ggmsQK', 'E2E测试用户', '13987654321', NULL, 1, NOW(), NOW(), 0, 1);

INSERT INTO `sys_user_role` VALUES (117, 26, 21, NOW());
INSERT INTO `sys_user_role` VALUES (118, 27, 22, NOW());

INSERT INTO `sys_tenant` VALUES (13, '安全监管中心', '91310000REGULATOR', 'REGULATOR', '监管员王', '13900009999', NULL, 1, 1, NULL, NULL, NULL, NOW(), NOW(), 0);
INSERT INTO `sys_role` VALUES (24, 13, '监管人员', 'REGULATOR', 1, NOW(), NOW(), 0);
INSERT INTO `sys_user` VALUES (29, 13, 'regulator01', '$2a$10$2iDziOJifFBiSCGyJaber.beEA5.YODEfwYoDDo5ekR4R3.ggmsQK', '监管员王', '13900009999', NULL, 1, NOW(), NOW(), 0, 1);
INSERT INTO `sys_user_role` VALUES (121, 29, 24, NOW());

INSERT INTO `biz_vehicle` VALUES (21, 12, 'E2E-TEST-001', 'E2EVIN00000000001', '氢燃料电池重卡', 30.00, NULL, 1, NOW(), NOW(), 0, 121.250000, 31.290000, 0.00, '上海测试基地');
INSERT INTO `biz_tank` VALUES (21, 12, 'TK-E2E-001', 'MOBILE', 50.00, 45.00, 0.0120, 1, NOW(), NOW(), 0, 28.50, -180.50, 72.00, 0.0200, 0.50, 1);
INSERT INTO `biz_transport_order` VALUES (101, 12, NULL, 'E2E-ORD-20260525', 'E2E-001', '液氢 500kg，上海→杭州', '液氢', '上海浦东', '杭州西湖', 121.500000, 31.230000, 120.150000, 30.280000, 500.00, NULL, NULL, NULL, NULL, 'CREATED', NULL, NULL, 15000.00, NULL, NOW(), NOW(), 0);

-- E2E 驾驶员 + tenant 12 DRIVER 角色
INSERT INTO `sys_role` VALUES (23, 12, '驾驶员', 'DRIVER', 1, NOW(), NOW(), 0);
INSERT INTO `sys_user` VALUES (28, 12, 'driver_e2e', '$2a$10$2iDziOJifFBiSCGyJaber.beEA5.YODEfwYoDDo5ekR4R3.ggmsQK', 'E2E驾驶员', '13911110001', NULL, 1, NOW(), NOW(), 0, 3);
INSERT INTO `sys_user_role` VALUES (119, 28, 23, NOW());

-- IoT 设备会话（10 条，8 传感器 + 2 车载GPS）
INSERT INTO `iot_device_session` VALUES (1, 'SENS-TK001-P', 1, 'SENSOR', 1, 'MQTT:/iot/sensor/SENS-TK001-P', NOW(), NOW(), NULL, 'TK-MOB-001 压力传感器', NOW(), NOW());
INSERT INTO `iot_device_session` VALUES (2, 'SENS-TK001-T', 1, 'SENSOR', 1, 'MQTT:/iot/sensor/SENS-TK001-T', NOW(), NOW(), NULL, 'TK-MOB-001 温度传感器', NOW(), NOW());
INSERT INTO `iot_device_session` VALUES (3, 'SENS-TK002-P', 1, 'SENSOR', 1, 'MQTT:/iot/sensor/SENS-TK002-P', NOW(), NOW(), NULL, 'TK-MOB-002 压力传感器', NOW(), NOW());
INSERT INTO `iot_device_session` VALUES (4, 'SENS-TK002-T', 1, 'SENSOR', 1, 'MQTT:/iot/sensor/SENS-TK002-T', NOW(), NOW(), NULL, 'TK-MOB-002 温度传感器', NOW(), NOW());
INSERT INTO `iot_device_session` VALUES (5, 'GPS-H2001', 1, 'GPS', 0, 'MQTT:/iot/gps/GPS-H2001', NULL, '2026-05-20 08:00:00', '2026-05-22 18:30:00', '沪A·H2001 车载GPS（离线）', '2026-05-20 08:00:00', NOW());
INSERT INTO `iot_device_session` VALUES (6, 'SENS-TK003-P', 2, 'SENSOR', 1, 'MQTT:/iot/sensor/SENS-TK003-P', NOW(), NOW(), NULL, 'TK-FIX-001 压力传感器', NOW(), NOW());
INSERT INTO `iot_device_session` VALUES (7, 'SENS-TK003-T', 2, 'SENSOR', 1, 'MQTT:/iot/sensor/SENS-TK003-T', NOW(), NOW(), NULL, 'TK-FIX-001 温度传感器', NOW(), NOW());
INSERT INTO `iot_device_session` VALUES (8, 'SENS-TK004-P', 2, 'SENSOR', 1, 'MQTT:/iot/sensor/SENS-TK004-P', NOW(), NOW(), NULL, 'TK-FIX-002 压力传感器', NOW(), NOW());
INSERT INTO `iot_device_session` VALUES (9, 'SENS-TK-005-压', 3, 'SENSOR', 1, 'MQTT:/iot/sensor/SENS-TK-005-压', NOW(), NOW(), NULL, 'TK-MOB-003 压力传感器', NOW(), NOW());
INSERT INTO `iot_device_session` VALUES (10, 'GPS-Y4001', 3, 'GPS', 1, 'MQTT:/iot/gps/GPS-Y4001', NOW(), '2026-05-10 06:00:00', NULL, '京A·Y4001 车载GPS（在线）', '2026-05-10 06:00:00', NOW());
"""

data = data.rstrip() + e2e

with open(path, 'w', encoding='utf-8') as f:
    f.write(data)

print('data.sql updated successfully')
print(f'  - Tenant names fixed (3,4,5)')
print(f'  - sys_role: 22 roles with correct codes')
print(f'  - sys_user_role: 21 correct assignments')
print(f'  - E2E test data added (tenants 11-12, users, vehicles, tanks, orders)')
print(f'  - IoT device sessions added (10 devices)')
