-- ============================================================
-- SmartPark 智慧停车系统数据库建表脚本 (MySQL 8.0)
-- 数据库名: smartparking (16 张核心业务表)
-- ============================================================

CREATE DATABASE IF NOT EXISTS `smartparking`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `smartparking`;

-- 1. 用户表 (双端共用: USER / ADMIN)
CREATE TABLE IF NOT EXISTS `appuser` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` VARCHAR(64) NOT NULL COMMENT '登录账号',
  `password` VARCHAR(128) NOT NULL COMMENT '加密密码',
  `nickname` VARCHAR(64) DEFAULT NULL COMMENT '昵称',
  `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
  `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
  `openid` VARCHAR(128) DEFAULT NULL COMMENT '微信OpenID',
  `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色: USER/ADMIN',
  `balance` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '钱包余额(元)',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1正常 0禁用',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_appuser_username` (`username`),
  UNIQUE KEY `uk_appuser_openid` (`openid`),
  KEY `idx_appuser_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- 2. 车辆表
CREATE TABLE IF NOT EXISTS `vehicle` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '所属用户ID',
  `plate_number` VARCHAR(20) NOT NULL COMMENT '车牌号',
  `vehicle_type` VARCHAR(20) NOT NULL DEFAULT 'SMALL' COMMENT '车型: SMALL小型车 MEDIUM中型车 LARGE大型车',
  `brand_model` VARCHAR(64) DEFAULT NULL COMMENT '品牌车型',
  `plate_color` VARCHAR(20) DEFAULT 'BLUE' COMMENT '车牌颜色: BLUE/GREEN/YELLOW',
  `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认车辆: 1是 0否',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vehicle_plate` (`plate_number`),
  KEY `idx_vehicle_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车主车辆表';

-- 3. 停车场表
CREATE TABLE IF NOT EXISTS `parkinglot` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` VARCHAR(100) NOT NULL COMMENT '停车场名称',
  `address` VARCHAR(255) NOT NULL COMMENT '详细地址',
  `longitude` DECIMAL(10, 6) NOT NULL COMMENT '经度(GCJ-02)',
  `latitude` DECIMAL(10, 6) NOT NULL COMMENT '纬度(GCJ-02)',
  `total_spaces` INT NOT NULL DEFAULT 0 COMMENT '总车位数',
  `available_spaces` INT NOT NULL DEFAULT 0 COMMENT '可用车位数',
  `cover_image` VARCHAR(255) DEFAULT NULL COMMENT '实景封面图',
  `phone` VARCHAR(32) DEFAULT NULL COMMENT '联系电话',
  `open_hours` VARCHAR(64) NOT NULL DEFAULT '24小时' COMMENT '营业时间',
  `status` VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT '状态: OPEN正常营业 PAUSED暂停营业 MAINTENANCE维护中',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_parkinglot_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='停车场信息表';

-- 4. 车位表
CREATE TABLE IF NOT EXISTS `parkingspace` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `lot_id` BIGINT NOT NULL COMMENT '所属停车场ID',
  `floor` VARCHAR(20) NOT NULL DEFAULT '1F' COMMENT '楼层: B2/B1/1F/2F',
  `area` VARCHAR(32) NOT NULL DEFAULT 'A' COMMENT '区域: VIP/A/B',
  `space_no` VARCHAR(32) NOT NULL COMMENT '车位编号',
  `space_type` VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '车位类型: NORMAL普通 VIP专属 CHARGING充电',
  `status` VARCHAR(20) NOT NULL DEFAULT 'FREE' COMMENT '状态: FREE空闲 OCCUPIED占用 RESERVED预约中 MAINTENANCE维护中',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_space_lot_no` (`lot_id`, `space_no`),
  KEY `idx_space_lot_floor_status` (`lot_id`, `floor`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车位信息表';

-- 5. 计费规则表
CREATE TABLE IF NOT EXISTS `chargerule` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `lot_id` BIGINT NOT NULL COMMENT '所属停车场ID',
  `rule_name` VARCHAR(100) NOT NULL COMMENT '规则名称',
  `vehicle_type` VARCHAR(20) NOT NULL DEFAULT 'SMALL' COMMENT '适用车型: SMALL/MEDIUM/LARGE',
  `free_minutes` INT NOT NULL DEFAULT 15 COMMENT '免费时长(分钟)',
  `first_hour_fee` DECIMAL(10, 2) NOT NULL DEFAULT 5.00 COMMENT '首小时费用(元)',
  `extra_hour_fee` DECIMAL(10, 2) NOT NULL DEFAULT 3.00 COMMENT '超时每小时费用(元)',
  `daily_cap` DECIMAL(10, 2) NOT NULL DEFAULT 50.00 COMMENT '单日封顶费用(元)',
  `effective_time` DATETIME NOT NULL COMMENT '生效时间',
  `expire_time` DATETIME NOT NULL COMMENT '失效时间',
  `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用: 1启用 0停用',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_rule_lot_type_enabled` (`lot_id`, `vehicle_type`, `enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='停车场计费规则表';

-- 6. 车位预约表
CREATE TABLE IF NOT EXISTS `reservation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '预约用户ID',
  `vehicle_id` BIGINT DEFAULT NULL COMMENT '车辆ID',
  `plate_number` VARCHAR(20) NOT NULL COMMENT '预约车牌号',
  `lot_id` BIGINT NOT NULL COMMENT '停车场ID',
  `space_id` BIGINT NOT NULL COMMENT '车位ID',
  `reserve_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '预约创建时间',
  `arrive_time` DATETIME NOT NULL COMMENT '预计到达时间',
  `expire_time` DATETIME NOT NULL COMMENT '预约过期时间',
  `reminded` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已发送即将过期提醒: 0否 1是',
  `status` VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED' COMMENT '状态: PENDING待确认 CONFIRMED已确认 USED已使用 CANCELLED已取消 EXPIRED已过期',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_res_user_status` (`user_id`, `status`),
  KEY `idx_res_status_expire` (`status`, `expire_time`),
  KEY `idx_res_plate_lot` (`plate_number`, `lot_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车位预约记录表';

-- 7. 停车进出记录表
CREATE TABLE IF NOT EXISTS `parkingrecord` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `lot_id` BIGINT NOT NULL COMMENT '停车场ID',
  `space_id` BIGINT DEFAULT NULL COMMENT '停放车位ID',
  `vehicle_id` BIGINT DEFAULT NULL COMMENT '绑定车辆ID',
  `plate_number` VARCHAR(20) NOT NULL COMMENT '识别车牌号',
  `entry_time` DATETIME NOT NULL COMMENT '入场时间',
  `exit_time` DATETIME DEFAULT NULL COMMENT '出场时间',
  `entry_image` VARCHAR(255) DEFAULT NULL COMMENT '入场抓拍图',
  `exit_image` VARCHAR(255) DEFAULT NULL COMMENT '出场抓拍图',
  `duration_minutes` BIGINT DEFAULT 0 COMMENT '停车总时长(分钟)',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PARKING' COMMENT '状态: PARKING在场 LEFT已离场',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_record_plate_status` (`plate_number`, `status`),
  KEY `idx_record_lot_entry` (`lot_id`, `entry_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车辆进出停车记录表';

-- 8. 停车订单表
CREATE TABLE IF NOT EXISTS `parkingorder` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_no` VARCHAR(40) NOT NULL COMMENT '业务订单号(如 P0202511261025007)',
  `record_id` BIGINT NOT NULL COMMENT '关联停车记录ID',
  `user_id` BIGINT DEFAULT NULL COMMENT '车主用户ID',
  `lot_id` BIGINT NOT NULL COMMENT '停车场ID',
  `plate_number` VARCHAR(20) NOT NULL COMMENT '车牌号',
  `duration_minutes` BIGINT NOT NULL DEFAULT 0 COMMENT '计费时长(分钟)',
  `original_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '应收原价(元)',
  `discount_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '优惠/月卡抵扣(元)',
  `pay_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '实付金额(元)',
  `user_coupon_id` BIGINT DEFAULT NULL COMMENT '核销的用户优惠券ID',
  `is_monthly_free` TINYINT NOT NULL DEFAULT 0 COMMENT '是否月卡免单: 1是 0否',
  `status` VARCHAR(20) NOT NULL DEFAULT 'UNPAID' COMMENT '状态: UNPAID待支付 PAID已支付 CANCELLED已取消 REFUNDED已退款',
  `pay_time` DATETIME DEFAULT NULL COMMENT '支付完成时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_order_user_status` (`user_id`, `status`),
  KEY `idx_order_lot_time` (`lot_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='停车订单表';

-- 9. 支付流水表
CREATE TABLE IF NOT EXISTS `payment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_id` BIGINT NOT NULL COMMENT '停车订单ID',
  `order_no` VARCHAR(40) NOT NULL COMMENT '业务订单号',
  `user_id` BIGINT DEFAULT NULL COMMENT '支付用户ID',
  `pay_channel` VARCHAR(32) NOT NULL COMMENT '支付渠道: BALANCE/WECHAT_SIMULATED/FREE',
  `transaction_no` VARCHAR(64) NOT NULL COMMENT '渠道流水号',
  `amount` DECIMAL(10, 2) NOT NULL COMMENT '支付金额(元)',
  `status` VARCHAR(20) NOT NULL DEFAULT 'SUCCESS' COMMENT '状态: PENDING/SUCCESS/FAILED/REFUNDED',
  `pay_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '支付时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_tx` (`transaction_no`),
  KEY `idx_payment_order` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付流水记录表';

-- 10. 月卡表
CREATE TABLE IF NOT EXISTS `monthlycard` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '所属用户ID',
  `lot_id` BIGINT NOT NULL COMMENT '适用停车场ID',
  `plate_number` VARCHAR(20) NOT NULL COMMENT '绑定车牌号',
  `card_type` VARCHAR(20) NOT NULL DEFAULT 'MONTH' COMMENT '卡类型: MONTH月卡 QUARTER季卡 YEAR年卡',
  `price` DECIMAL(10, 2) NOT NULL COMMENT '购买价格(元)',
  `start_date` DATE NOT NULL COMMENT '生效日期',
  `end_date` DATE NOT NULL COMMENT '到期日期',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE正常 EXPIRED已过期 REFUNDED已退卡',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_card_plate_lot` (`plate_number`, `lot_id`, `status`),
  KEY `idx_card_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='停车场月卡表';

-- 11. 优惠券模板表
CREATE TABLE IF NOT EXISTS `coupon` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` VARCHAR(100) NOT NULL COMMENT '优惠券名称',
  `coupon_type` VARCHAR(20) NOT NULL COMMENT '类型: FREE免费停车券 DISCOUNT折扣券 DEDUCT满减券',
  `discount_value` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '面值(折扣券存0.75表示7.5折,满减存金额)',
  `min_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '使用门槛金额(元)',
  `total_count` INT NOT NULL DEFAULT 100 COMMENT '发行总量',
  `remain_count` INT NOT NULL DEFAULT 100 COMMENT '剩余可领数量',
  `valid_start` DATE NOT NULL COMMENT '有效期开始',
  `valid_end` DATE NOT NULL COMMENT '有效期结束',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1上架 0下架',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券模板表';

-- 12. 用户领券表
CREATE TABLE IF NOT EXISTS `usercoupon` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `coupon_id` BIGINT NOT NULL COMMENT '优惠券模板ID',
  `status` VARCHAR(20) NOT NULL DEFAULT 'UNUSED' COMMENT '状态: UNUSED未使用 USED已使用 EXPIRED已过期',
  `receive_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
  `use_time` DATETIME DEFAULT NULL COMMENT '核销时间',
  `order_id` BIGINT DEFAULT NULL COMMENT '核销关联订单ID',
  PRIMARY KEY (`id`),
  KEY `idx_uc_user_status` (`user_id`, `status`),
  KEY `idx_uc_coupon` (`coupon_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券实例表';

-- 13. 余额充值记录表
CREATE TABLE IF NOT EXISTS `rechargerecord` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `amount` DECIMAL(10, 2) NOT NULL COMMENT '充值金额(元)',
  `balance_before` DECIMAL(10, 2) NOT NULL COMMENT '充值前余额',
  `balance_after` DECIMAL(10, 2) NOT NULL COMMENT '充值后余额',
  `channel` VARCHAR(32) NOT NULL DEFAULT 'WECHAT_SIMULATED' COMMENT '充值渠道',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_recharge_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包充值流水表';

-- 14. 余额消费记录表
CREATE TABLE IF NOT EXISTS `consumerecord` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `biz_type` VARCHAR(32) NOT NULL COMMENT '消费类型: PARKING/MONTHLY_CARD',
  `biz_no` VARCHAR(64) NOT NULL COMMENT '关联业务单号',
  `amount` DECIMAL(10, 2) NOT NULL COMMENT '消费金额(元)',
  `balance_before` DECIMAL(10, 2) NOT NULL COMMENT '消费前余额',
  `balance_after` DECIMAL(10, 2) NOT NULL COMMENT '消费后余额',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_consume_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包消费流水表';

-- 15. 系统通知表
CREATE TABLE IF NOT EXISTS `notification` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '接收用户ID',
  `title` VARCHAR(100) NOT NULL COMMENT '通知标题',
  `content` VARCHAR(500) NOT NULL COMMENT '通知内容',
  `msg_type` VARCHAR(32) NOT NULL DEFAULT 'SYSTEM' COMMENT '类型: RESERVE_EXPIRE/ORDER_PAY/SYSTEM',
  `is_read` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读: 0未读 1已读',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_notice_user_read` (`user_id`, `is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户站内通知表';

-- 16. 意见反馈表
CREATE TABLE IF NOT EXISTS `feedback` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '提交用户ID',
  `content` VARCHAR(1000) NOT NULL COMMENT '反馈内容',
  `images` VARCHAR(1000) DEFAULT NULL COMMENT '反馈图片(JSON数组)',
  `reply` VARCHAR(1000) DEFAULT NULL COMMENT '管理员回复',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING待处理 REPLIED已回复',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `reply_time` DATETIME DEFAULT NULL COMMENT '回复时间',
  PRIMARY KEY (`id`),
  KEY `idx_feedback_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户意见反馈表';
