-- ============================================================
-- SmartPark 智慧停车系统初始化演示数据
-- 默认账号密码（演示环境明文/后续可切 BCrypt）:
--   管理员: admin / admin123
--   车主用户: demo / 123456
-- ============================================================

USE `smartparking`;

-- 1. 初始化用户
INSERT INTO `appuser` (`id`, `username`, `password`, `nickname`, `phone`, `role`, `balance`, `status`) VALUES
  (1, 'admin', 'admin123', '系统管理员', '13800000001', 'ADMIN', 0.00, 1),
  (2, 'demo', '123456', '张轩', '13800000002', 'USER', 500.00, 1)
ON DUPLICATE KEY UPDATE `nickname` = VALUES(`nickname`);

-- 2. 初始化车辆
INSERT INTO `vehicle` (`id`, `user_id`, `plate_number`, `vehicle_type`, `brand_model`, `plate_color`, `is_default`) VALUES
  (1, 2, '京A88729', 'SMALL', '奥迪 A4L', 'BLUE', 1),
  (2, 2, '京AD95527', 'SMALL', '比亚迪 汉EV', 'GREEN', 0)
ON DUPLICATE KEY UPDATE `brand_model` = VALUES(`brand_model`);

-- 3. 初始化示范停车场（GCJ-02 坐标系）
INSERT INTO `parkinglot` (`id`, `name`, `address`, `longitude`, `latitude`, `total_spaces`, `available_spaces`, `phone`, `open_hours`, `status`) VALUES
  (1, '国贸商城停车场', '北京市朝阳区建国门外大街1号', 116.458564, 39.909652, 3, 3, '010-65057890', '24小时', 'OPEN'),
  (2, '京东总部大厦停车场', '北京市大兴区科创十一街18号', 116.564952, 39.786712, 4, 4, '010-89180000', '24小时', 'OPEN'),
  (3, '五道口购物中心停车场', '北京市海淀区成府路28号', 116.337845, 39.992912, 2, 1, '010-62668890', '08:00-22:00', 'OPEN'),
  (4, '朝阳医院停车场', '北京市朝阳区工体南路8号', 116.454712, 39.921931, 2, 2, '010-85231000', '24小时', 'OPEN'),
  (5, '西单大悦城停车场', '北京市西城区西单北大街131号', 116.373121, 39.910762, 2, 2, '010-66012345', '09:00-22:00', 'OPEN')
ON DUPLICATE KEY UPDATE `available_spaces` = VALUES(`available_spaces`);

-- 4. 初始化分楼层车位
INSERT INTO `parkingspace` (`id`, `lot_id`, `floor`, `area`, `space_no`, `space_type`, `status`) VALUES
  (1, 1, 'B1', 'VIP', 'VIP01', 'VIP', 'FREE'),
  (2, 1, 'B1', 'VIP', 'VIP02', 'VIP', 'FREE'),
  (3, 1, 'B2', 'A', 'A101', 'CHARGING', 'FREE'),
  (4, 2, '1F', 'A', 'P1-A01', 'NORMAL', 'FREE'),
  (5, 2, '1F', 'A', 'P1-A02', 'CHARGING', 'FREE'),
  (6, 2, '2F', 'A', 'P2-A01', 'NORMAL', 'FREE'),
  (7, 2, '2F', 'A', 'P2-A02', 'NORMAL', 'FREE'),
  (8, 3, 'B1', 'A', 'W-01', 'NORMAL', 'OCCUPIED'),
  (9, 3, 'B1', 'A', 'W-02', 'NORMAL', 'FREE'),
  (10, 4, '1F', 'A', 'C-01', 'NORMAL', 'FREE'),
  (11, 4, '1F', 'A', 'C-02', 'NORMAL', 'FREE'),
  (12, 5, 'B2', 'B', 'X-01', 'CHARGING', 'FREE'),
  (13, 5, 'B2', 'B', 'X-02', 'NORMAL', 'FREE')
ON DUPLICATE KEY UPDATE `status` = VALUES(`status`);

-- 5. 初始化计费规则（与停车场详情保持单一真相源）
INSERT INTO `chargerule` (`id`, `lot_id`, `rule_name`, `vehicle_type`, `free_minutes`, `first_hour_fee`, `extra_hour_fee`, `daily_cap`, `effective_time`, `expire_time`, `enabled`) VALUES
  (1, 1, '国贸-小型车标准计费', 'SMALL', 15, 12.00, 6.00, 100.00, '2025-01-01 00:00:00', '2028-12-31 23:59:59', 1),
  (2, 2, '京东总部-小型车标准计费', 'SMALL', 60, 5.00, 2.00, 40.00, '2025-01-01 00:00:00', '2028-12-31 23:59:59', 1),
  (3, 3, '五道口-小型车标准计费', 'SMALL', 20, 10.00, 5.00, 80.00, '2025-01-01 00:00:00', '2028-12-31 23:59:59', 1),
  (4, 4, '朝阳医院-小型车标准计费', 'SMALL', 15, 6.00, 3.00, 50.00, '2025-01-01 00:00:00', '2028-12-31 23:59:59', 1),
  (5, 5, '西单大悦城-小型车标准计费', 'SMALL', 30, 8.00, 4.00, 60.00, '2025-01-01 00:00:00', '2028-12-31 23:59:59', 1)
ON DUPLICATE KEY UPDATE `first_hour_fee` = VALUES(`first_hour_fee`);

-- 6. 初始化优惠券模板与用户领券
INSERT INTO `coupon` (`id`, `name`, `coupon_type`, `discount_value`, `min_amount`, `total_count`, `remain_count`, `valid_start`, `valid_end`, `status`) VALUES
  (1, '节假日通用7.5折', 'DISCOUNT', 0.75, 20.00, 500, 499, '2025-01-01', '2028-12-31', 1),
  (2, '双12狂欢9折券', 'DISCOUNT', 0.90, 30.00, 500, 499, '2025-01-01', '2028-12-31', 1),
  (3, '首次停车免费券', 'FREE', 0.00, 0.00, 1000, 999, '2025-01-01', '2028-12-31', 1)
ON DUPLICATE KEY UPDATE `remain_count` = VALUES(`remain_count`);

INSERT INTO `usercoupon` (`id`, `user_id`, `coupon_id`, `status`) VALUES
  (1, 2, 1, 'UNUSED'),
  (2, 2, 2, 'UNUSED')
ON DUPLICATE KEY UPDATE `status` = VALUES(`status`);

-- 7. 初始化示例月卡与通知
INSERT INTO `monthlycard` (`id`, `user_id`, `lot_id`, `plate_number`, `card_type`, `price`, `start_date`, `end_date`, `status`) VALUES
  (1, 2, 2, '京A88729', 'MONTH', 200.00, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 'ACTIVE')
ON DUPLICATE KEY UPDATE `end_date` = VALUES(`end_date`);

INSERT INTO `notification` (`id`, `user_id`, `title`, `content`, `msg_type`, `is_read`) VALUES
  (1, 2, '欢迎使用 SmartPark 智慧停车', '您已绑定车辆 京A88729，支持地图找位、在线预约与无感自动计费。', 'SYSTEM', 0)
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`);
