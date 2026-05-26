-- 通知系统增强：新增消息类型和已读字段
ALTER TABLE biz_notification_record ADD COLUMN msg_type VARCHAR(32) DEFAULT 'SYSTEM' COMMENT '消息类型: ORDER/ALARM/SYSTEM/DEMAND/CERTIFICATE';
ALTER TABLE biz_notification_record ADD COLUMN is_read TINYINT(1) DEFAULT 0 COMMENT '是否已读: 0-未读, 1-已读';
ALTER TABLE biz_notification_record ADD INDEX idx_target_read (target, is_read);
