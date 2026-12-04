-- ----------------------------
-- 课程购物车与多课合并结算
--
-- 1) 新增 learning_cart 课程购物车表
-- 2) learning_shop_order 增加 pay_batch_no 批次号与索引
--
-- 幂等，可重复执行。
-- ----------------------------

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `learning_cart` (
  `cart_id`     bigint       NOT NULL AUTO_INCREMENT COMMENT '购物车ID',
  `user_id`     bigint       NOT NULL COMMENT '用户ID',
  `course_id`   bigint       NOT NULL COMMENT '课程ID',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`cart_id`),
  UNIQUE KEY `uk_user_course` (`user_id`, `course_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程购物车';

SET @col_exists = (SELECT COUNT(1) FROM information_schema.columns
                    WHERE table_schema = database()
                      AND table_name = 'learning_shop_order'
                      AND column_name = 'pay_batch_no');
SET @ddl = IF(@col_exists = 0,
    'ALTER TABLE learning_shop_order ADD COLUMN pay_batch_no varchar(32) DEFAULT NULL COMMENT ''合并结算批次号'' AFTER order_no',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists = (SELECT COUNT(1) FROM information_schema.statistics
                    WHERE table_schema = database()
                      AND table_name = 'learning_shop_order'
                      AND index_name = 'idx_pay_batch');
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE learning_shop_order ADD KEY idx_pay_batch (pay_batch_no)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
