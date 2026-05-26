-- ===========================================================================
-- 数据一致性修复 (最终版)
-- 1. 设置车辆1的储罐绑定
-- 2. 修正告警6级别为提示(0)
-- ===========================================================================

-- 车辆1 (沪A·H2001) 绑定储罐1 (TK-MOB-001)
UPDATE biz_vehicle SET bind_tank_id = 1 WHERE id = 1;

-- 修正告警6：从 警告(1) 改为 提示(0)
UPDATE biz_alarm SET
    alarm_level = 0,
    alarm_type = 'SPEED',
    alarm_content = '车辆 沪A·H2003 当前速度72.5km/h，低于经济时速80km/h，建议优化驾驶习惯',
    alarm_value = 72.50,
    threshold_value = 80.00
WHERE id = 6;

-- ============================
-- 验证
-- ============================
-- 车辆储罐绑定
SELECT v.id, v.plate_no, v.bind_tank_id, t.tank_no
FROM biz_vehicle v
LEFT JOIN biz_tank t ON v.bind_tank_id = t.id
WHERE v.tenant_id = 1
ORDER BY v.id;

-- tenant 1 告警分布
SELECT alarm_level,
  CASE alarm_level WHEN 0 THEN '提示' WHEN 1 THEN '警告' WHEN 2 THEN '严重' END AS level_name,
  COUNT(*) AS cnt
FROM biz_alarm
WHERE tenant_id = 1
GROUP BY alarm_level ORDER BY alarm_level;
