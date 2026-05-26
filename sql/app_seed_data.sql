-- ============================================================
-- App 端种子数据补丁
-- 用途：为 App 端消息通知、证书预警等功能提供演示数据
-- 执行方式：Navicat 右键 hc_platform → 运行 SQL 文件
-- ============================================================

-- 1. 补全通知记录的 msg_type 和 is_read（如果已有数据缺少这些字段）
UPDATE biz_notification_record SET msg_type = 'ALARM' WHERE id = 1 AND msg_type IS NULL;
UPDATE biz_notification_record SET msg_type = 'ALARM' WHERE id = 2 AND msg_type IS NULL;
UPDATE biz_notification_record SET msg_type = 'ORDER' WHERE id = 3 AND msg_type IS NULL;
UPDATE biz_notification_record SET msg_type = 'DEMAND' WHERE id = 4 AND msg_type IS NULL;
UPDATE biz_notification_record SET msg_type = 'ALARM' WHERE id = 5 AND msg_type IS NULL;
UPDATE biz_notification_record SET is_read = 0 WHERE is_read IS NULL;

-- 2. 为 App 驾驶员（user_id=3, driver_hd_01）添加站内信
INSERT INTO biz_notification_record (title, content, channel, msg_type, target, status, is_read, create_time)
SELECT * FROM (SELECT
    '新任务分配' AS title,
    '调度员已向您分配运输任务 HY-ORD-20260601003（液氢 500kg），请尽快前往装货。' AS content,
    'IN_APP' AS channel,
    'ORDER' AS msg_type,
    '3' AS target,
    1 AS status,
    0 AS is_read,
    DATE_SUB(NOW(), INTERVAL 30 MINUTE) AS create_time
) t WHERE NOT EXISTS (SELECT 1 FROM biz_notification_record WHERE content = t.content);

-- 3. 为驾驶员添加 BOG 告警消息
INSERT INTO biz_notification_record (title, content, channel, msg_type, target, status, is_read, create_time)
SELECT * FROM (SELECT
    'BOG 蒸发率偏高预警' AS title,
    '车辆沪A·H2001 储罐 BOG 蒸发率 0.52%/h，已超过高风险阈值，建议就近前往泄压点。' AS content,
    'IN_APP' AS channel,
    'ALARM' AS msg_type,
    '3' AS target,
    1 AS status,
    0 AS is_read,
    DATE_SUB(NOW(), INTERVAL 1 HOUR) AS create_time
) t WHERE NOT EXISTS (SELECT 1 FROM biz_notification_record WHERE content = t.content);

-- 4. 为驾驶员添加系统通知（证书到期提醒）
INSERT INTO biz_notification_record (title, content, channel, msg_type, target, status, is_read, create_time)
SELECT * FROM (SELECT
    '证书即将到期提醒' AS title,
    '您的危险品运输从业资格证将于 30 天后到期，请及时办理续期。' AS content,
    'IN_APP' AS channel,
    'CERTIFICATE' AS msg_type,
    '3' AS target,
    1 AS status,
    0 AS is_read,
    DATE_SUB(NOW(), INTERVAL 2 HOUR) AS create_time
) t WHERE NOT EXISTS (SELECT 1 FROM biz_notification_record WHERE content = t.content);

-- 5. 为仓管员（user_id=7, warehouse01）添加站内信
INSERT INTO biz_notification_record (title, content, channel, msg_type, target, status, is_read, create_time)
SELECT * FROM (SELECT
    '新交接单待处理' AS title,
    '订单 HY-ORD-20260601001 已到达仓库，请进行装货确认。' AS content,
    'IN_APP' AS channel,
    'ORDER' AS msg_type,
    '7' AS target,
    1 AS status,
    0 AS is_read,
    DATE_SUB(NOW(), INTERVAL 15 MINUTE) AS create_time
) t WHERE NOT EXISTS (SELECT 1 FROM biz_notification_record WHERE content = t.content);

-- 6. 为仓管员添加系统通知
INSERT INTO biz_notification_record (title, content, channel, msg_type, target, status, is_read, create_time)
SELECT * FROM (SELECT
    '设施检验提醒' AS title,
    '储罐 TK-001 下次检验日期为 2026-07-15，距今日还有 68 天。' AS content,
    'IN_APP' AS channel,
    'SYSTEM' AS msg_type,
    '7' AS target,
    1 AS status,
    1 AS is_read,
    DATE_SUB(NOW(), INTERVAL 1 DAY) AS create_time
) t WHERE NOT EXISTS (SELECT 1 FROM biz_notification_record WHERE content = t.content);

-- 7. 为仓管员添加历史已读消息
INSERT INTO biz_notification_record (title, content, channel, msg_type, target, status, is_read, create_time)
SELECT * FROM (SELECT
    '卸货完成通知' AS title,
    '订单 HY-ORD-20260530005 已签收完成，电子回单已生成。' AS content,
    'IN_APP' AS channel,
    'ORDER' AS msg_type,
    '7' AS target,
    1 AS status,
    1 AS is_read,
    DATE_SUB(NOW(), INTERVAL 2 DAY) AS create_time
) t WHERE NOT EXISTS (SELECT 1 FROM biz_notification_record WHERE content = t.content);

-- 8. 确保所有用户有通知偏好记录
INSERT INTO biz_notification_preference (user_id, channel, enabled, create_time, update_time)
SELECT user_id, channel, 1, NOW(), NOW()
FROM (
    SELECT DISTINCT u.id AS user_id, c.channel AS channel
    FROM sys_user u
    CROSS JOIN (SELECT 'IN_APP' AS channel UNION SELECT 'SMS' UNION SELECT 'APP_PUSH' UNION SELECT 'EMAIL') c
) pairs
WHERE NOT EXISTS (
    SELECT 1 FROM biz_notification_preference p
    WHERE p.user_id = pairs.user_id AND p.channel = pairs.channel
);

-- 9. 将部分即将到期的证书设为短期内过期（用于 App 证书预警演示）
UPDATE biz_person_credential
SET expire_date = DATE_ADD(CURDATE(), INTERVAL 15 DAY)
WHERE user_id = 3 AND expire_date > DATE_ADD(CURDATE(), INTERVAL 90 DAY);

UPDATE biz_vehicle_certificate
SET expire_date = DATE_ADD(CURDATE(), INTERVAL 10 DAY)
WHERE id = 1 AND expire_date > DATE_ADD(CURDATE(), INTERVAL 90 DAY);

UPDATE biz_vehicle_certificate
SET expire_date = DATE_SUB(CURDATE(), INTERVAL 5 DAY)
WHERE id = 2 AND expire_date > CURDATE();

-- 10. 确保异常报告有 tenant_id
UPDATE biz_exception_report er
INNER JOIN biz_transport_order o ON er.order_id = o.id
SET er.tenant_id = o.tenant_id
WHERE er.tenant_id IS NULL AND er.order_id > 0;

UPDATE biz_exception_report er
INNER JOIN sys_user u ON er.driver_user_id = u.id
SET er.tenant_id = u.tenant_id
WHERE er.tenant_id IS NULL;
