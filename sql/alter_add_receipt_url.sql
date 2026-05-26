-- 新增缺失字段
ALTER TABLE biz_transport_order ADD COLUMN cancel_reason VARCHAR(500) DEFAULT NULL COMMENT '取消原因';
ALTER TABLE biz_transport_order ADD COLUMN receipt_url VARCHAR(500) DEFAULT NULL COMMENT '电子回单PDF路径';
