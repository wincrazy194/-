-- Auto-generated from hc_platform.sql dump (2026-05-14)
-- Complete schema matching data.sql INSERT column order

CREATE TABLE IF NOT EXISTS _test_conn (
    `id` int NULL DEFAULT NULL
);

CREATE TABLE IF NOT EXISTS biz_alarm (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业/租户ID',
    `order_id` bigint NULL DEFAULT NULL COMMENT '关联运输订单ID',
    `vehicle_id` bigint NULL DEFAULT NULL COMMENT '关联车辆ID',
    `alarm_type` varchar(32) NOT NULL COMMENT '告警类型: PRESSURE(压力异常) / TEMP(温度异常) / GPS_DEVIATION(偏航) / SPEED(超速) / BOG(蒸发率超标) / OTHER',
    `alarm_level` tinyint NOT NULL DEFAULT 0 COMMENT '告警级别: 0-提示 1-警告 2-严重',
    `alarm_content` varchar(512) NULL DEFAULT NULL COMMENT '告警内容描述',
    `alarm_value` decimal(10, 2) NULL DEFAULT NULL COMMENT '告警触发值',
    `threshold_value` decimal(10, 2) NULL DEFAULT NULL COMMENT '触发阈值',
    `location` varchar(128) NULL DEFAULT NULL COMMENT '告警发生位置信息',
    `status` tinyint NOT NULL DEFAULT 0 COMMENT '处理状态: 0-未处理 1-已处理 2-已忽略',
    `handler_remark` varchar(512) NULL DEFAULT NULL COMMENT '处理备注',
    `handler_user_id` bigint NULL DEFAULT NULL COMMENT '处理人ID',
    `handle_time` datetime NULL DEFAULT NULL COMMENT '处理时间',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_alarm_type`(`alarm_type` ASC),
    INDEX `idx_status`(`status` ASC),
    INDEX `idx_create_time`(`create_time` ASC)
);

CREATE TABLE IF NOT EXISTS biz_alarm_rule (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业/租户ID',
    `rule_name` varchar(128) NOT NULL DEFAULT '',
    `alarm_type` varchar(32) NOT NULL COMMENT '告警类型: PRESSURE(压力) / TEMP(温度) / GPS_DEVIATION(偏航) / SPEED(超速) / BOG(蒸发率超标) / OTHER',
    `condition` varchar(16) NOT NULL COMMENT '条件运算符: GT(大于) / LT(小于) / BETWEEN(区间) / EQ(等于)',
    `threshold_value` decimal(10, 2) NOT NULL COMMENT '阈值下限',
    `threshold_value2` decimal(10, 2) NULL DEFAULT NULL COMMENT '阈值上限(condition=BETWEEN时使用)',
    `alarm_level` tinyint NOT NULL DEFAULT 0 COMMENT '告警级别: 0=提示 1=警告 2=严重',
    `notify_channel` varchar(256) NULL DEFAULT NULL COMMENT '通知渠道(JSON数组: [\"SMS\",\"APP_PUSH\",\"IN_APP\"])',
    `device_type` varchar(32) NULL DEFAULT NULL COMMENT '适用设备类型, NULL=全部设备',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0=禁用 1=启用',
    `remark` varchar(256) NULL DEFAULT NULL COMMENT '备注说明',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_alarm_type`(`alarm_type` ASC),
    INDEX `idx_status`(`status` ASC)
);

CREATE TABLE IF NOT EXISTS biz_demand (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '需求发布端ID(通常为加氢站/仓储服务商)',
    `demand_no` varchar(64) NOT NULL COMMENT '外部需求寻车单号',
    `goods_type` varchar(64) NOT NULL COMMENT '货物类型分类',
    `quantity` int NOT NULL DEFAULT 0,
    `start_address` varchar(255) NOT NULL COMMENT '装货起始基站地址',
    `start_lng_lat` varchar(64) NOT NULL DEFAULT '',
    `end_address` varchar(255) NOT NULL COMMENT '目标卸货地址',
    `end_lng_lat` varchar(64) NOT NULL DEFAULT '',
    `expect_time_start` datetime NOT NULL COMMENT '容许提货时间窗-开启',
    `expect_time_end` datetime NOT NULL COMMENT '容许送达时间窗-截止',
    `bidding_type` tinyint NOT NULL DEFAULT 0,
    `budget_amount` decimal(10, 2) NULL DEFAULT NULL COMMENT '基础一口价/设定的运费封顶(元)',
    `demand_mode` tinyint NOT NULL DEFAULT 1 COMMENT '需求模式: 1=市场大厅(储运分离) 2=内部派发(储运一体)',
    `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态集: -1草稿(未发布) 0大厅待匹配 1选标中 2已达成 9已过期',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_demand_tenant`(`tenant_id` ASC),
    INDEX `idx_demand_status`(`status` ASC),
    UNIQUE INDEX `uk_demand_no`(`demand_no` ASC)
);

CREATE TABLE IF NOT EXISTS biz_demand_bid (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `demand_id` bigint NOT NULL COMMENT '关联需求ID',
    `bidder_tenant_id` bigint NOT NULL COMMENT '报价方企业ID',
    `bid_amount` decimal(10, 2) NOT NULL COMMENT '报价金额(元)',
    `remark` varchar(256) NULL DEFAULT NULL COMMENT '报价备注',
    `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0待确认 1已中标 2已拒绝 3已过期',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_demand_id`(`demand_id` ASC),
    INDEX `idx_bidder_tenant`(`bidder_tenant_id` ASC),
    INDEX `idx_status`(`status` ASC)
);

CREATE TABLE IF NOT EXISTS biz_exception_report (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `order_id` bigint NOT NULL COMMENT '关联运输订单ID',
    `driver_user_id` bigint NOT NULL COMMENT '上报异常的驾驶员ID',
    `exception_type` varchar(64) NOT NULL DEFAULT '',
    `description` text NULL COMMENT '异常描述',
    `attachments` varchar(1024) NULL DEFAULT NULL COMMENT '现场照片/录音附件(JSON数组)',
    `report_time` datetime NOT NULL COMMENT '异常发生时间(允许补报过去的时间)',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '平台接收时间',
    `tenant_id` bigint NULL DEFAULT NULL COMMENT '租户ID',
    `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0待处理 1处理中 2已解决 3已忽略',
    `handle_user_id` bigint NULL DEFAULT NULL COMMENT '处理人用户ID',
    `handle_remark` varchar(500) NULL DEFAULT NULL COMMENT '处理备注',
    `handle_time` datetime NULL DEFAULT NULL COMMENT '处理时间',
    PRIMARY KEY (`id`),
    INDEX `idx_order_id`(`order_id` ASC),
    INDEX `idx_report_time`(`report_time` ASC)
);

CREATE TABLE IF NOT EXISTS biz_export_task (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业(租户ID)',
    `export_type` varchar(32) NOT NULL COMMENT '导出类型: order/alarm/finance',
    `start_time` varchar(32) NULL DEFAULT NULL COMMENT '开始时间',
    `end_time` varchar(32) NULL DEFAULT NULL COMMENT '结束时间',
    `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0待处理 1处理中 2已完成 3失败',
    `file_path` varchar(255) NULL DEFAULT NULL COMMENT '导出文件路径',
    `error_msg` varchar(500) NULL DEFAULT NULL COMMENT '错误信息',
    `create_by` varchar(64) NULL DEFAULT NULL COMMENT '提交人',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_status`(`status` ASC),
    INDEX `idx_create_time`(`create_time` ASC)
);

CREATE TABLE IF NOT EXISTS biz_hydrogen_facility (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业/租户ID',
    `facility_no` varchar(64) NOT NULL COMMENT '设施唯一编号',
    `facility_name` varchar(128) NOT NULL COMMENT '设施名称',
    `facility_type` varchar(32) NOT NULL COMMENT '设施类型: STORAGE_STATION(储氢站) REFUELING_STATION(加氢站) TRANSFER_POINT(中转站)',
    `location` varchar(256) NULL DEFAULT NULL COMMENT '设施地址',
    `lng` decimal(10, 6) NULL DEFAULT NULL COMMENT '经度',
    `lat` decimal(10, 6) NULL DEFAULT NULL COMMENT '纬度',
    `design_capacity` decimal(10, 2) NULL DEFAULT NULL COMMENT '设计总容量(kg)',
    `max_pressure` decimal(10, 2) NULL DEFAULT NULL COMMENT '最大工作压力(MPa)',
    `contact_name` varchar(64) NULL DEFAULT NULL COMMENT '现场负责人',
    `contact_phone` varchar(32) NULL DEFAULT NULL COMMENT '联系电话',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0停用 1正常 2维护中',
    `remark` varchar(512) NULL DEFAULT NULL COMMENT '备注说明',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE INDEX `uk_facility_no`(`facility_no` ASC),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_facility_type`(`facility_type` ASC),
    INDEX `idx_status`(`status` ASC)
);

CREATE TABLE IF NOT EXISTS biz_inspection_reminder (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业(租户ID)',
    `target_type` varchar(32) NOT NULL COMMENT '检测对象类型: VEHICLE/TANK',
    `target_id` bigint NOT NULL DEFAULT 0,
    `target_no` varchar(64) NULL DEFAULT NULL COMMENT '检测对象编号(车牌号或罐体编号)',
    `inspection_type` varchar(64) NOT NULL COMMENT '检验类型: 年检/季检/压力容器检验/危化品运输检验等',
    `last_inspection_date` date NULL DEFAULT NULL COMMENT '上次检验日期',
    `next_inspection_date` date NOT NULL COMMENT '下次检验到期日期',
    `days_before` int NOT NULL DEFAULT 30 COMMENT '提前N天提醒',
    `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0待检验 1已检验',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_target`(`target_type` ASC, `target_id` ASC),
    INDEX `idx_next_date`(`next_inspection_date` ASC),
    INDEX `idx_status`(`status` ASC)
);

CREATE TABLE IF NOT EXISTS biz_notification_preference (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `user_id` bigint NOT NULL COMMENT '用户ID',
    `tenant_id` bigint NULL COMMENT '租户ID（多租户隔离）',
    `channel` varchar(20) NOT NULL COMMENT '通知渠道: SMS/APP_PUSH/IN_APP',
    `enabled` tinyint NOT NULL DEFAULT 1 COMMENT '是否开启: 0关闭 1开启',
    `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE INDEX `uk_user_channel`(`user_id` ASC, `channel` ASC)
);

CREATE TABLE IF NOT EXISTS biz_notification_record (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NULL COMMENT '租户ID（多租户隔离）',
    `title` varchar(200) NOT NULL COMMENT '通知标题',
    `content` text NOT NULL COMMENT '通知内容',
    `channel` varchar(20) NOT NULL COMMENT '渠道: SMS/APP_PUSH/IN_APP',
    `target` varchar(100) NOT NULL COMMENT '接收人标识',
    `status` tinyint NULL DEFAULT 0 COMMENT '发送状态: 0-待发送 1-成功 2-失败',
    `error_msg` varchar(500) NULL DEFAULT NULL COMMENT '错误信息',
    `extra_json` text NULL COMMENT '扩展数据(JSON)',
    `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
    `msg_type` varchar(32) NULL DEFAULT 'SYSTEM' COMMENT '消息类型: ORDER/ALARM/SYSTEM/DEMAND/CERTIFICATE',
    `is_read` tinyint(1) NULL DEFAULT 0 COMMENT '是否已读: 0-未读, 1-已读',
    PRIMARY KEY (`id`),
    INDEX `idx_channel`(`channel` ASC),
    INDEX `idx_target`(`target` ASC),
    INDEX `idx_create_time`(`create_time` ASC),
    INDEX `idx_target_read`(`target` ASC, `is_read` ASC)
);

CREATE TABLE IF NOT EXISTS biz_order_node_log (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `order_id` bigint NOT NULL COMMENT '订单从属外键',
    `node_type` varchar(32) NOT NULL COMMENT '工序类型标识: SIGN_IN(签到) -> UPLOAD_EMPTY(传磅单) -> LOADED(装配完毕验码) -> ON_ROAD_REPORT(途经报平安) -> UNLOADED(送达签名)',
    `executor_user_id` bigint NOT NULL COMMENT '实机持扫码机操作确认的人(仓管员/装卸主管或主驾)',
    `location_lng_lat` varchar(64) NULL DEFAULT NULL COMMENT '提交时的强制校验GPS(用于防飞单)',
    `snapshot_imgs` varchar(1024) NULL DEFAULT NULL COMMENT '现场表具或外观拍摄照片群(JSON)',
    `signature_url` varchar(512) NULL DEFAULT NULL COMMENT 'E签宝留痕笔迹图片链',
    `hash_proof` varchar(255) NULL DEFAULT NULL COMMENT '存证哈希(区块链存证预留)',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_order_id`(`order_id` ASC)
);

CREATE TABLE IF NOT EXISTS biz_person_credential (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业/租户ID',
    `user_id` bigint NOT NULL COMMENT '关联用户ID',
    `cert_type` varchar(64) NOT NULL DEFAULT 'unknown',
    `cert_no` varchar(128) NOT NULL DEFAULT '',
    `cert_url` varchar(512) NULL DEFAULT NULL COMMENT '证书扫描件URL',
    `issue_date` date NULL DEFAULT NULL COMMENT '发证日期',
    `expire_date` date NULL DEFAULT NULL COMMENT '到期日期',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0失效 1有效 2即将到期(360天内)',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_user_id`(`user_id` ASC),
    INDEX `idx_expire_date`(`expire_date` ASC)
);

CREATE TABLE IF NOT EXISTS biz_report_template (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业/租户ID',
    `template_name` varchar(128) NOT NULL DEFAULT '',
    `report_type` varchar(64) NOT NULL DEFAULT '',
    `time_range` varchar(16) NOT NULL DEFAULT 'MONTH' COMMENT '默认时间范围: TODAY / YESTERDAY / WEEK / MONTH / CUSTOM',
    `columns` text NULL COMMENT '展示列配置(JSON数组)',
    `filters` text NULL COMMENT '过滤条件配置(JSON对象)',
    `sort_field` varchar(64) NULL DEFAULT NULL COMMENT '排序字段',
    `sort_order` varchar(4) NULL DEFAULT 'DESC' COMMENT '排序方向: ASC / DESC',
    `is_public` tinyint NOT NULL DEFAULT 0 COMMENT '可见性: 0=私有 1=公开共享',
    `creator_id` varchar(64) NULL DEFAULT NULL COMMENT '创建人ID',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_report_type`(`report_type` ASC),
    INDEX `idx_is_public`(`is_public` ASC)
);

CREATE TABLE IF NOT EXISTS biz_tank (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业',
    `tank_no` varchar(64) NOT NULL COMMENT '罐体/设施唯一编号',
    `tank_type` varchar(32) NOT NULL COMMENT '设备类别: MOBILE(管束车槽罐) FIXED(气站固定储气单元)',
    `capacity` decimal(10, 2) NULL DEFAULT NULL COMMENT '设计容积(m³)',
    `max_pressure` decimal(10, 2) NULL DEFAULT NULL COMMENT '设计压力承受上限(MPa)',
    `insulation_factor` decimal(10, 4) NULL DEFAULT NULL COMMENT '绝热系数(BOG预警核心计算因子)',
    `status` tinyint NOT NULL DEFAULT 1,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `del_flag` tinyint NOT NULL DEFAULT 0,
    `current_pressure` decimal(10, 2) NULL DEFAULT NULL COMMENT '当前压力(MPa)',
    `current_temperature` decimal(10, 2) NULL DEFAULT NULL COMMENT '当前温度(℃)',
    `current_liquid_level` decimal(5, 2) NULL DEFAULT NULL COMMENT '当前液位(%)',
    `bog_rate` decimal(10, 4) NULL DEFAULT NULL COMMENT 'BOG蒸发率(%/h)',
    `h2_concentration` decimal(10, 2) NULL DEFAULT NULL COMMENT 'H₂浓度(ppm)',
    `sensor_status` tinyint NOT NULL DEFAULT 1 COMMENT '传感器状态: 0离线 1正常 2异常 3维护中',
    PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS biz_tank_sensor (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业/租户ID',
    `tank_id` bigint NOT NULL COMMENT '关联储罐/设施ID',
    `sensor_id` varchar(64) NOT NULL COMMENT '传感器设备编号',
    `sensor_type` varchar(32) NOT NULL COMMENT '传感器类型: PRESSURE / TEMPERATURE / LIQUID_LEVEL / H2_CONCENTRATION / VIBRATION',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0离线 1在线 2故障',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE INDEX `uk_tank_sensor`(`tank_id` ASC, `sensor_id` ASC),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_sensor_type`(`sensor_type` ASC)
);

CREATE TABLE IF NOT EXISTS biz_tenant_qualification (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '关联企业ID',
    `cert_type` varchar(32) NOT NULL COMMENT '证件类型: BUSINESS_LICENSE / DANGEROUS_BUSINESS / DANGEROUS_TRANSPORT / SAFETY_PRODUCTION',
    `cert_url` varchar(512) NOT NULL COMMENT '资质文件URL',
    `issue_date` date NULL DEFAULT NULL COMMENT '发证日期',
    `expire_date` date NULL DEFAULT NULL COMMENT '到期日期',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0失效 1有效 2即将到期(360天内) 3待审核',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_expire_date`(`expire_date` ASC)
);

CREATE TABLE IF NOT EXISTS biz_transport_order (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '最终执行承运的运输企业ID (核心安全隔离墙)',
    `demand_id` bigint NULL DEFAULT NULL COMMENT '挂钩的大厅源需求单ID (PS: \"储运一体化\"模式属于内部派发，无需求单直接为空)',
    `order_no` varchar(64) NOT NULL COMMENT '履约系统全局唯一单号',
    `display_no` varchar(20) NULL DEFAULT NULL COMMENT '对外显示单号',
    `cargo_desc` varchar(128) NOT NULL COMMENT '货物安全规格描述(用于指引司机)',
    `goods_type` varchar(32) NULL DEFAULT NULL COMMENT '货物类型',
    `start_address` varchar(256) NULL DEFAULT NULL COMMENT '提货地',
    `end_address` varchar(256) NULL DEFAULT NULL COMMENT '卸货地',
    `start_lng` decimal(10, 6) NULL DEFAULT NULL COMMENT '起点经度',
    `start_lat` decimal(10, 6) NULL DEFAULT NULL COMMENT '起点纬度',
    `end_lng` decimal(10, 6) NULL DEFAULT NULL COMMENT '终点经度',
    `end_lat` decimal(10, 6) NULL DEFAULT NULL COMMENT '终点纬度',
    `cargo_weight` decimal(10, 2) NOT NULL COMMENT '定额重量(kg)',
    `driver_user_id` bigint NULL DEFAULT NULL COMMENT '后台调度员为本单匹配分配的主驾司机ID',
    `driver_name` varchar(64) NULL DEFAULT NULL COMMENT '驾驶员姓名',
    `vehicle_id` bigint NULL DEFAULT NULL COMMENT '排班指定的关联货车ID',
    `plate_no` varchar(32) NULL DEFAULT NULL COMMENT '车牌号',
    `state_machine` varchar(32) NOT NULL DEFAULT 'CREATED' COMMENT '订单内核流状态机(避免乱序): CREATED(刚创建) -> DISPATCHED(已分配运力) -> LOADING(装货中) -> ON_WAY(高风险在途) -> UNLOADING(卸货节点) -> FINISHED(签回单完结) / CANCELLED(已取消)',
    `contract_url` varchar(512) NULL DEFAULT NULL COMMENT '区块链电子合同或OSS生成的PDF链接地址',
    `receipt_url` varchar(512) NULL DEFAULT NULL COMMENT '电子回单PDF链接地址（含节点时间轴+签收信息）',
    `total_fee` decimal(12, 2) NULL DEFAULT NULL COMMENT '核素结算运费',
    `cancel_reason` varchar(512) NULL DEFAULT NULL COMMENT '取消原因',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE INDEX `uk_order_no`(`order_no` ASC),
    INDEX `idx_driver`(`driver_user_id` ASC),
    INDEX `idx_order_tenant`(`tenant_id` ASC),
    INDEX `idx_order_state`(`state_machine` ASC),
    INDEX `idx_order_vehicle`(`vehicle_id` ASC)
);

CREATE TABLE IF NOT EXISTS biz_vehicle (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属运输公司(租户ID)',
    `plate_no` varchar(32) NOT NULL COMMENT '车牌号',
    `vin` varchar(64) NULL DEFAULT NULL COMMENT '车架号',
    `vehicle_type` varchar(64) NULL DEFAULT NULL COMMENT '车型',
    `max_load` decimal(10, 2) NULL DEFAULT NULL COMMENT '最大载重(吨)',
    `bind_tank_id` bigint NULL DEFAULT NULL COMMENT '当前绑定的移动储氢罐ID',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0停用 1空闲 2交接中 3长途运输中 4维修',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `del_flag` tinyint NOT NULL DEFAULT 0,
    `lng` decimal(10, 6) NULL DEFAULT NULL COMMENT '实时GPS经度',
    `lat` decimal(10, 6) NULL DEFAULT NULL COMMENT '实时GPS纬度',
    `speed` decimal(8, 2) NULL DEFAULT 0.00 COMMENT '实时速度(km/h)',
    `current_address` varchar(255) NULL DEFAULT NULL COMMENT '当前地址',
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC)
);

CREATE TABLE IF NOT EXISTS biz_vehicle_certificate (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL COMMENT '所属企业(租户ID)',
    `vehicle_id` bigint NOT NULL COMMENT '关联车辆ID',
    `cert_type` varchar(64) NOT NULL COMMENT '证书类型: 行驶证/道路运输证/危险品标志证/环保合格证等',
    `cert_no` varchar(128) NULL DEFAULT NULL COMMENT '证书编号',
    `cert_url` varchar(255) NULL DEFAULT NULL COMMENT '证书附件URL',
    `issue_date` date NULL DEFAULT NULL COMMENT '发证日期',
    `expire_date` date NULL DEFAULT NULL COMMENT '到期日期',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0已过期 1正常 2即将到期(30天内)',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_vehicle_id`(`vehicle_id` ASC),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_expire_date`(`expire_date` ASC)
);

CREATE TABLE IF NOT EXISTS bog_risk_assessment (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
    `tenant_id` bigint NOT NULL COMMENT '租户ID（企业）',
    `tank_id` bigint NOT NULL COMMENT '储罐ID',
    `tank_no` varchar(50) NULL DEFAULT NULL COMMENT '储罐编号（冗余，便于查询）',
    `pressure` decimal(10, 3) NULL DEFAULT NULL COMMENT '当前压力(MPa)',
    `temperature` decimal(10, 2) NULL DEFAULT NULL COMMENT '当前温度(℃)',
    `liquid_level` decimal(10, 2) NULL DEFAULT NULL COMMENT '当前液位(%)',
    `bog_rate` decimal(10, 3) NULL DEFAULT NULL COMMENT 'BOG蒸发率(%/h)',
    `h2_concentration` decimal(10, 2) NULL DEFAULT NULL COMMENT '氢气浓度(ppm)',
    `risk_level` varchar(20) NOT NULL COMMENT '风险等级: HIGH/MEDIUM/LOW',
    `risk_score` decimal(10, 2) NULL DEFAULT NULL COMMENT '风险评分(0-100)',
    `suggestion` text NULL COMMENT '处理建议',
    `alarm_triggered` tinyint(1) NULL DEFAULT 0 COMMENT '是否触发告警: 0-否, 1-是',
    `assessment_time` datetime NOT NULL COMMENT '评估时间',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_tank`(`tenant_id` ASC, `tank_id` ASC),
    INDEX `idx_assessment_time`(`assessment_time` ASC),
    INDEX `idx_risk_level`(`risk_level` ASC)
);

CREATE TABLE IF NOT EXISTS bog_threshold_config (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
    `tenant_id` bigint NOT NULL COMMENT '租户ID（0表示全局默认）',
    `tank_type` varchar(50) NULL DEFAULT NULL COMMENT '储罐类型: MOBILE-移动, FIXED-固定, NULL-全部',
    `bog_threshold_critical` decimal(10, 3) NOT NULL DEFAULT 0.500 COMMENT '严重阈值(%/h)',
    `bog_threshold_warning` decimal(10, 3) NOT NULL DEFAULT 0.300 COMMENT '预警阈值(%/h)',
    `pressure_threshold_critical` decimal(10, 3) NULL DEFAULT NULL COMMENT '压力严重阈值(MPa)',
    `pressure_threshold_warning` decimal(10, 3) NULL DEFAULT NULL COMMENT '压力预警阈值(MPa)',
    `temperature_threshold_critical` decimal(10, 2) NULL DEFAULT NULL COMMENT '温度严重阈值(℃)',
    `temperature_threshold_warning` decimal(10, 2) NULL DEFAULT NULL COMMENT '温度预警阈值(℃)',
    `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态: 0-禁用, 1-启用',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_tenant`(`tenant_id` ASC)
);

CREATE TABLE IF NOT EXISTS iot_device_command (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `device_id` varchar(64) NOT NULL COMMENT '目标设备ID',
    `tenant_id` bigint NOT NULL COMMENT '所属企业/租户ID',
    `command_type` varchar(32) NOT NULL COMMENT '指令类型: REBOOT(重启) REPORT(上报数据) CALIBRATE(校准) CONFIG(参数配置) ALARM(告警确认)',
    `command_content` text NULL COMMENT '指令内容(JSON格式)',
    `send_status` tinyint NOT NULL DEFAULT 0 COMMENT '发送状态: 0待发送 1已发送 2执行成功 3执行失败',
    `response_content` text NULL COMMENT '设备响应内容',
    `send_time` datetime NULL DEFAULT NULL COMMENT '指令发送时间',
    `response_time` datetime NULL DEFAULT NULL COMMENT '响应接收时间',
    `operator_id` varchar(64) NULL DEFAULT NULL COMMENT '操作人ID',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_device_id`(`device_id` ASC),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_send_status`(`send_status` ASC)
);

CREATE TABLE IF NOT EXISTS iot_device_session (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `device_id` varchar(64) NOT NULL COMMENT '设备唯一标识',
    `tenant_id` bigint NOT NULL COMMENT '所属企业/租户ID',
    `device_type` varchar(32) NULL DEFAULT NULL COMMENT '设备类型: TANK_SENSOR(储罐传感器) GPS(定位终端) CAMERA(视频监控)',
    `online_status` tinyint NOT NULL DEFAULT 0 COMMENT '在线状态: 0离线 1在线 2故障',
    `channel_info` varchar(256) NULL DEFAULT NULL COMMENT 'Netty通道标识(JSON: {channelId, ip, port})',
    `last_heartbeat` datetime NULL DEFAULT NULL COMMENT '最后心跳时间',
    `connect_time` datetime NULL DEFAULT NULL COMMENT '最近一次连接时间',
    `disconnect_time` datetime NULL DEFAULT NULL COMMENT '断开连接时间',
    `remark` varchar(256) NULL DEFAULT NULL COMMENT '备注',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE INDEX `uk_device_id`(`device_id` ASC),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_online_status`(`online_status` ASC)
);

CREATE TABLE IF NOT EXISTS iot_gps_track (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `device_id` varchar(50) NOT NULL COMMENT '设备ID (GPS-车牌)',
    `tenant_id` bigint NOT NULL,
    `lng` decimal(10, 6) NOT NULL COMMENT '经度',
    `lat` decimal(10, 6) NOT NULL COMMENT '纬度',
    `speed` decimal(8, 2) NULL DEFAULT NULL COMMENT '速度 km/h',
    `direction` int NULL DEFAULT NULL COMMENT '方向角',
    `gps_time` datetime NOT NULL COMMENT 'GPS 时间',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_device_time`(`device_id` ASC, `gps_time` ASC)
);

CREATE TABLE IF NOT EXISTS sys_config (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `config_group` varchar(64) NOT NULL COMMENT '配置分组: MATCH_SCORE(匹配权重) / BOG_RISK(BOG阈值) / SYSTEM(系统开关)',
    `config_key` varchar(128) NOT NULL COMMENT '配置键',
    `config_value` text NULL COMMENT '配置值(JSON格式)',
    `config_desc` varchar(256) NULL DEFAULT NULL COMMENT '配置描述',
    `version` int NOT NULL DEFAULT 1 COMMENT '版本号(乐观锁)',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE INDEX `uk_group_key`(`config_group` ASC, `config_key` ASC)
);

CREATE TABLE IF NOT EXISTS sys_config_log (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `config_id` bigint NOT NULL COMMENT '配置项ID',
    `config_group` varchar(64) NOT NULL COMMENT '配置分组',
    `config_key` varchar(128) NOT NULL COMMENT '配置键',
    `old_value` text NULL COMMENT '变更前的值',
    `new_value` text NULL COMMENT '变更后的值',
    `operator_id` bigint NULL DEFAULT NULL COMMENT '操作人ID',
    `operator_name` varchar(64) NULL DEFAULT NULL COMMENT '操作人姓名',
    `remark` varchar(512) NULL DEFAULT NULL COMMENT '变更备注/原因',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_config_id`(`config_id` ASC),
    INDEX `idx_create_time`(`create_time` ASC)
);

CREATE TABLE IF NOT EXISTS sys_oper_log (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID(0=平台级操作)',
    `user_id` bigint NULL DEFAULT NULL COMMENT '操作用户ID',
    `username` varchar(64) NULL DEFAULT NULL COMMENT '操作用户名',
    `module` varchar(64) NULL DEFAULT NULL COMMENT '操作模块: ORDER(订单) / MARKET(大厅) / RESOURCE(资产) / ALARM(告警) / USER(人员) / CONFIG(配置)',
    `oper_type` varchar(32) NULL DEFAULT NULL COMMENT '操作类型: CREATE / UPDATE / DELETE / LOGIN / HANDLE / EXPORT',
    `oper_desc` varchar(512) NULL DEFAULT NULL COMMENT '操作描述',
    `request_url` varchar(512) NULL DEFAULT NULL COMMENT '请求URL',
    `request_method` varchar(16) NULL DEFAULT NULL COMMENT '请求方法: GET/POST/PUT/DELETE',
    `request_body` text NULL COMMENT '请求参数(JSON)',
    `response_body` text NULL COMMENT '响应结果(JSON)',
    `ip_addr` varchar(64) NULL DEFAULT NULL COMMENT '操作IP地址',
    `cost_ms` bigint NULL DEFAULT NULL COMMENT '操作耗时(毫秒)',
    `status` tinyint NOT NULL DEFAULT 0 COMMENT '操作结果: 0-成功 1-失败',
    `error_msg` varchar(1024) NULL DEFAULT NULL COMMENT '错误信息',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_user_id`(`user_id` ASC),
    INDEX `idx_module`(`module` ASC),
    INDEX `idx_oper_type`(`oper_type` ASC),
    INDEX `idx_create_time`(`create_time` ASC)
);

CREATE TABLE IF NOT EXISTS sys_role (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    `tenant_id` bigint NOT NULL COMMENT '租户ID (控制哪些角色归属哪个企业类型)',
    `role_name` varchar(64) NOT NULL COMMENT '角色名称(如:运输调度员,驾驶员,仓管员)',
    `role_code` varchar(64) NOT NULL COMMENT '角色编码',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0禁用 1正常',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `del_flag` tinyint NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS sys_tenant (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '租户/企业ID',
    `name` varchar(128) NOT NULL DEFAULT '',
    `credit_code` varchar(64) NOT NULL DEFAULT '',
    `enterprise_type` varchar(32) NOT NULL COMMENT '类型: INTEGRATED(综合), STORAGE_PROVIDER(仓储), TRANSPORT_PROVIDER(运输), REFUELING_STATION(加氢站)',
    `contact_name` varchar(64) NULL DEFAULT NULL COMMENT '联系人',
    `contact_phone` varchar(32) NULL DEFAULT NULL COMMENT '联系电话',
    `license_url` varchar(512) NULL DEFAULT NULL COMMENT '营业执照/资质文件URL',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0禁用 1正常 2待审核',
    `audit_status` tinyint NOT NULL DEFAULT 0 COMMENT '审核状态: 0待审核 1通过 2驳回',
    `audit_remark` varchar(512) NULL DEFAULT NULL COMMENT '审核备注/驳回原因',
    `audit_time` datetime NULL DEFAULT NULL COMMENT '审核时间',
    `auditor_id` bigint NULL DEFAULT NULL COMMENT '审核人ID',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    INDEX `idx_audit_status`(`audit_status` ASC)
);

CREATE TABLE IF NOT EXISTS sys_user (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `tenant_id` bigint NOT NULL COMMENT '归属企业/租户ID (数据隔离核心锚点)',
    `username` varchar(64) NOT NULL COMMENT '登录账号(手机/工号)',
    `password` varchar(128) NOT NULL COMMENT '加密后的密码',
    `real_name` varchar(64) NULL DEFAULT NULL COMMENT '真实姓名',
    `phone` varchar(32) NULL DEFAULT NULL COMMENT '联系电话',
    `avatar` varchar(500) NULL DEFAULT NULL COMMENT '头像URL',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0禁用 1正常',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `del_flag` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `role_id` bigint NULL DEFAULT NULL COMMENT '主角色ID',
    PRIMARY KEY (`id`),
    INDEX `idx_tenant_id`(`tenant_id` ASC),
    INDEX `idx_role_id`(`role_id` ASC)
);

CREATE TABLE IF NOT EXISTS sys_user_role (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `user_id` bigint NOT NULL COMMENT '用户ID',
    `role_id` bigint NOT NULL COMMENT '角色ID',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE INDEX `uk_user_role`(`user_id` ASC, `role_id` ASC),
    INDEX `idx_role_id`(`role_id` ASC)
);

CREATE TABLE IF NOT EXISTS tsdb_sensor_data (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `device_id` varchar(100) NOT NULL,
    `sensor_type` varchar(50) NOT NULL,
    `value` double NOT NULL,
    `ts` datetime NOT NULL,
    PRIMARY KEY (`id`),
    INDEX `idx_device_ts`(`device_id` ASC, `ts` ASC)
);
