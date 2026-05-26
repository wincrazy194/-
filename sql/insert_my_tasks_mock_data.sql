-- =============================================
-- 为 admin 用户 (ID=1) 生成 my-tasks 测试订单
-- 覆盖 7 个状态中的 5 个进行中/起始状态
-- =============================================

-- 1. 运输中 (ON_WAY) - 可操作：开始卸货
INSERT INTO `biz_transport_order` (`id`, `tenant_id`, `demand_id`, `order_no`, `cargo_desc`, `cargo_weight`, `driver_user_id`, `vehicle_id`, `state_machine`, `contract_url`, `receipt_url`, `total_fee`, `cancel_reason`, `create_time`, `update_time`) VALUES
(20, 1, NULL, 'ORD-TEST-20260430-001', '液氢 200kg，杭州至上海', 200.00, 1, 1, 'ON_WAY', NULL, NULL, 3500.00, NULL, '2026-04-29 08:00:00', NOW());

-- 2. 装货中 (LOADING) - 可操作：确认出发
INSERT INTO `biz_transport_order` (`id`, `tenant_id`, `demand_id`, `order_no`, `cargo_desc`, `cargo_weight`, `driver_user_id`, `vehicle_id`, `state_machine`, `contract_url`, `receipt_url`, `total_fee`, `cancel_reason`, `create_time`, `update_time`) VALUES
(21, 1, NULL, 'ORD-TEST-20260430-002', '高压气氢 100kg，园区内部调拨', 100.00, 1, 2, 'LOADING', NULL, NULL, 1200.00, NULL, '2026-04-29 09:00:00', NOW());

-- 3. 已派车 (DISPATCHED) - 可操作：开始装货
INSERT INTO `biz_transport_order` (`id`, `tenant_id`, `demand_id`, `order_no`, `cargo_desc`, `cargo_weight`, `driver_user_id`, `vehicle_id`, `state_machine`, `contract_url`, `receipt_url`, `total_fee`, `cancel_reason`, `create_time`, `update_time`) VALUES
(22, 1, NULL, 'ORD-TEST-20260430-003', '液氢 150kg，杭州至南京', 150.00, 1, 1, 'DISPATCHED', NULL, NULL, 2800.00, NULL, '2026-04-29 10:00:00', NOW());

-- 4. 卸货中 (UNLOADING) - 可操作：确认签收
INSERT INTO `biz_transport_order` (`id`, `tenant_id`, `demand_id`, `order_no`, `cargo_desc`, `cargo_weight`, `driver_user_id`, `vehicle_id`, `state_machine`, `contract_url`, `receipt_url`, `total_fee`, `cancel_reason`, `create_time`, `update_time`) VALUES
(23, 1, NULL, 'ORD-TEST-20260430-004', '液氢 300kg，杭州至苏州', 300.00, 1, 2, 'UNLOADING', NULL, NULL, 4200.00, NULL, '2026-04-29 11:00:00', NOW());

-- 5. 已完成 (FINISHED) - 仅作展示，不可操作
INSERT INTO `biz_transport_order` (`id`, `tenant_id`, `demand_id`, `order_no`, `cargo_desc`, `cargo_weight`, `driver_user_id`, `vehicle_id`, `state_machine`, `contract_url`, `receipt_url`, `total_fee`, `cancel_reason`, `create_time`, `update_time`) VALUES
(24, 1, NULL, 'ORD-TEST-20260430-005', '高压气氢 80kg，园区配送（已完成）', 80.00, 1, 1, 'FINISHED', NULL, NULL, 900.00, NULL, '2026-04-28 07:00:00', '2026-04-28 18:00:00');

-- 6. 已取消 (CANCELLED) - 仅作展示，不可操作
INSERT INTO `biz_transport_order` (`id`, `tenant_id`, `demand_id`, `order_no`, `cargo_desc`, `cargo_weight`, `driver_user_id`, `vehicle_id`, `state_machine`, `contract_url`, `receipt_url`, `total_fee`, `cancel_reason`, `create_time`, `update_time`) VALUES
(25, 1, NULL, 'ORD-TEST-20260430-006', '液氢 50kg，临时取消订单', 50.00, 1, 2, 'CANCELLED', NULL, NULL, NULL, '承运方临时调度冲突', '2026-04-28 06:00:00', '2026-04-28 06:30:00');
