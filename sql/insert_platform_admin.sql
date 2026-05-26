-- 新增平台超级管理员账号（可查看全部企业数据）
-- 用户名：platform_admin / 密码：123456

-- 1. 新增平台方租户
INSERT INTO `sys_tenant` (`id`, `name`, `enterprise_type`, `credit_code`, `contact_name`, `contact_phone`, `status`, `audit_status`)
VALUES (5, '氢储运平台运营方', 'INTEGRATED', '91000000MA00PLATFORM', '平台管理员', '13800000000', 1, 1);

-- 2. 新增平台管理员用户（关联角色6=PLATFORM_ADMIN）
INSERT INTO `sys_user` (`id`, `tenant_id`, `username`, `password`, `real_name`, `phone`, `role_id`, `status`)
VALUES (18, 5, 'platform_admin', 'e10adc3949ba59abbe56e057f20f883e', '平台管理员', '13800000000', 6, 1);
