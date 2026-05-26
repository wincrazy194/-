-- 给 biz_exception_report 表添加处理状态和租户隔离字段
ALTER TABLE biz_exception_report
  ADD COLUMN tenant_id BIGINT DEFAULT NULL COMMENT '租户ID',
  ADD COLUMN status TINYINT NOT NULL DEFAULT 0 COMMENT '状态: 0待处理 1处理中 2已解决 3已忽略',
  ADD COLUMN handle_user_id BIGINT DEFAULT NULL COMMENT '处理人用户ID',
  ADD COLUMN handle_remark VARCHAR(500) DEFAULT NULL COMMENT '处理备注',
  ADD COLUMN handle_time DATETIME DEFAULT NULL COMMENT '处理时间';

-- 给已有数据回填 tenant_id（从关联订单取）
UPDATE biz_exception_report er
  INNER JOIN biz_transport_order o ON er.order_id = o.id
  SET er.tenant_id = o.tenant_id
  WHERE er.tenant_id IS NULL AND er.order_id > 0;

-- 无法关联订单的记录，从司机用户取租户
UPDATE biz_exception_report er
  INNER JOIN sys_user u ON er.driver_user_id = u.id
  SET er.tenant_id = u.tenant_id
  WHERE er.tenant_id IS NULL;
