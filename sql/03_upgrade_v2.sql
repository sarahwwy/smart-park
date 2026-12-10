-- ============================================================
-- SmartPark 2.0 增量升级脚本（融合 YunParking 六大核心设计）
-- ============================================================

USE `smartparking`;

-- [6A] 1. 分时段（峰谷）计费规则子表
CREATE TABLE IF NOT EXISTS `chargerule_period` (
  `id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  `rule_id` BIGINT NOT NULL COMMENT '关联 chargerule.id',
  `period_name` VARCHAR(64) NOT NULL COMMENT '时段名称(如 日间高峰/夜间低谷)',
  `start_time` TIME NOT NULL COMMENT '开始时间(如 08:00:00)',
  `end_time` TIME NOT NULL COMMENT '结束时间(如 20:00:00)',
  `hourly_fee` DECIMAL(10, 2) NOT NULL COMMENT '该时段每小时单价(元)',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY `idx_cp_rule` (`rule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分时段计费规则子表';

-- [6A] 2. 订单退款与撤销审计表
CREATE TABLE IF NOT EXISTS `refund_audit` (
  `id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `order_no` VARCHAR(40) NOT NULL COMMENT '订单号',
  `user_id` BIGINT DEFAULT NULL COMMENT '车主用户ID',
  `refund_amount` DECIMAL(10, 2) NOT NULL COMMENT '退款金额(元)',
  `refund_channel` VARCHAR(32) NOT NULL COMMENT '退回渠道: BALANCE/WECHAT_SIMULATED',
  `reason` VARCHAR(255) NOT NULL COMMENT '退款原因',
  `operator_id` BIGINT DEFAULT NULL COMMENT '操作管理员ID',
  `status` VARCHAR(20) NOT NULL DEFAULT 'SUCCESS' COMMENT '状态: SUCCESS/FAILED',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY `idx_refund_order` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单退款审计表';

-- [6B] 3. 车牌识别低置信度/异常人工复核表
CREATE TABLE IF NOT EXISTS `plate_audit_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  `lot_id` BIGINT NOT NULL COMMENT '停车场ID',
  `raw_plate` VARCHAR(20) DEFAULT NULL COMMENT 'OCR原始识别车牌',
  `corrected_plate` VARCHAR(20) DEFAULT NULL COMMENT '人工修正车牌',
  `confidence` DECIMAL(5, 4) NOT NULL DEFAULT 0.0000 COMMENT '识别置信度',
  `capture_image` VARCHAR(255) DEFAULT NULL COMMENT '抓拍图路径',
  `direction` VARCHAR(20) NOT NULL DEFAULT 'ENTRY' COMMENT '方向: ENTRY/EXIT',
  `reason` VARCHAR(255) DEFAULT NULL COMMENT '进入复核原因',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING/APPROVED/REJECTED',
  `operator_id` BIGINT DEFAULT NULL COMMENT '处理管理员ID',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `handle_time` DATETIME DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车牌识别人工复核表';

-- [6B] 4. IoT 智能硬件设备台账表
CREATE TABLE IF NOT EXISTS `iot_device` (
  `id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  `lot_id` BIGINT NOT NULL COMMENT '所属停车场ID',
  `space_id` BIGINT DEFAULT NULL COMMENT '绑定车位ID(地磁/充电桩)',
  `device_code` VARCHAR(64) NOT NULL COMMENT '设备编码',
  `device_name` VARCHAR(100) NOT NULL COMMENT '设备名称',
  `device_type` VARCHAR(32) NOT NULL COMMENT '类型: GATE_CAMERA/GEOMAGNETIC/CHARGER',
  `online_status` VARCHAR(20) NOT NULL DEFAULT 'ONLINE' COMMENT '状态: ONLINE/OFFLINE/FAULT',
  `last_heartbeat` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_iot_code` (`device_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IoT设备台账表';

-- [6B] 5. 设备异常告警与运维工单表
CREATE TABLE IF NOT EXISTS `dev_warning_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  `device_id` BIGINT NOT NULL COMMENT '设备ID',
  `lot_id` BIGINT NOT NULL COMMENT '停车场ID',
  `warning_type` VARCHAR(32) NOT NULL COMMENT '告警类型: SENSOR_FAULT/OFFLINE',
  `warning_msg` VARCHAR(255) NOT NULL COMMENT '告警描述',
  `status` VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT '状态: OPEN/RESOLVED',
  `handle_remark` VARCHAR(255) DEFAULT NULL COMMENT '处理备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `resolve_time` DATETIME DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备告警运维工单表';

-- [6C] 6. 车位表扩展平面坐标与共享属性
ALTER TABLE `parkingspace`
  ADD COLUMN `pos_x` INT NOT NULL DEFAULT 15 COMMENT '平面图X坐标(0-100)',
  ADD COLUMN `pos_y` INT NOT NULL DEFAULT 20 COMMENT '平面图Y坐标(0-100)',
  ADD COLUMN `is_shared` TINYINT NOT NULL DEFAULT 0 COMMENT '是否业主共享车位: 1是 0否',
  ADD COLUMN `owner_user_id` BIGINT DEFAULT NULL COMMENT '车位所属业主ID';

-- [6C] 7. 业主共享私家车位发布与审核表
CREATE TABLE IF NOT EXISTS `shared_space_listing` (
  `id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  `owner_user_id` BIGINT NOT NULL COMMENT '业主用户ID',
  `lot_id` BIGINT NOT NULL COMMENT '停车场ID',
  `space_id` BIGINT NOT NULL COMMENT '车位ID',
  `share_start` DATETIME NOT NULL COMMENT '共享开始时间',
  `share_end` DATETIME NOT NULL COMMENT '共享结束时间',
  `hourly_price` DECIMAL(10, 2) NOT NULL COMMENT '共享小时单价(元)',
  `owner_ratio` DECIMAL(4, 2) NOT NULL DEFAULT 0.70 COMMENT '业主分成比例(默认70%)',
  `audit_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态: PENDING/APPROVED/REJECTED',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '发布状态: ACTIVE/BOOKED/CLOSED',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY `idx_share_lot_status` (`lot_id`, `audit_status`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='共享车位发布审核表';
