-- 修正：沪A·H2004 的ID是11，不是4
UPDATE `biz_vehicle` SET lng = 121.4500, lat = 31.2200, speed = 0, current_address = '上海市浦东新区维修中心' WHERE id = 11;

-- 验证
SELECT id, plate_no, status, lng, lat, speed, current_address
FROM biz_vehicle
WHERE tenant_id = 1
ORDER BY id;
