-- 储氢设施独立实体表 (固定式储氢站/加氢站等)
-- 与 biz_tank(移动罐体) 区分，管理固定储氢设施的数字档案
-- ===========================================================================

CREATE TABLE `biz_hydrogen_facility` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tenant_id` bigint NOT NULL COMMENT '所属企业/租户ID',
  `facility_no` varchar(64) NOT NULL COMMENT '设施唯一编号',
  `facility_name` varchar(128) NOT NULL COMMENT '设施名称',
  `facility_type` varchar(32) NOT NULL COMMENT '设施类型: STORAGE_STATION(储氢站) REFUELING_STATION(加氢站) TRANSFER_POINT(中转站)',
  `location` varchar(256) DEFAULT NULL COMMENT '设施地址',
  `lng` decimal(10,6) DEFAULT NULL COMMENT '经度',
  `lat` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  `design_capacity` decimal(10,2) DEFAULT NULL COMMENT '设计总容量(kg)',
  `max_pressure` decimal(10,2) DEFAULT NULL COMMENT '最大工作压力(MPa)',
  `contact_name` varchar(64) DEFAULT NULL COMMENT '现场负责人',
  `contact_phone` varchar(32) DEFAULT NULL COMMENT '联系电话',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态: 0停用 1正常 2维护中',
  `remark` varchar(512) DEFAULT NULL COMMENT '备注说明',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `del_flag` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_facility_no` (`facility_no`),
  KEY `idx_tenant_id` (`tenant_id`),
  KEY `idx_facility_type` (`facility_type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='固定式储氢设施数字档案表';
