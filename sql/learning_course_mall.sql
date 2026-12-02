-- ----------------------------
-- 课程商城数据库迁移
--
-- 1) learning_course 增加作者 / 售价 / 审核字段
-- 2) 新增课程购买关系、卖家收益账户、用户资金流水
-- 3) learning_shop_order 增加卖家字段，课程订单复用统一订单表
--
-- 幂等；执行前备份开发库；执行后执行 sql/learning_course_mall_menu.sql。
-- ----------------------------

SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS add_course_mall_column;
DELIMITER //
CREATE PROCEDURE add_course_mall_column(IN p_table VARCHAR(64), IN p_column VARCHAR(64), IN p_definition VARCHAR(500))
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
         WHERE table_schema = database() AND table_name = p_table AND column_name = p_column
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_column, '` ', p_definition);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END//
DELIMITER ;

CALL add_course_mall_column('learning_course', 'author_id', 'bigint DEFAULT NULL COMMENT ''课程作者用户ID'' AFTER category_id');
CALL add_course_mall_column('learning_course', 'price', 'decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT ''课程售价，0为免费'' AFTER author_id');
CALL add_course_mall_column('learning_course', 'audit_status', 'varchar(20) NOT NULL DEFAULT ''APPROVED'' COMMENT ''审核状态 PENDING/APPROVED/REJECTED'' AFTER price');
CALL add_course_mall_column('learning_course', 'audit_remark', 'varchar(500) DEFAULT NULL COMMENT ''审核意见'' AFTER audit_status');
CALL add_course_mall_column('learning_course', 'audit_by', 'varchar(64) DEFAULT NULL COMMENT ''审核人'' AFTER audit_remark');
CALL add_course_mall_column('learning_course', 'audit_time', 'datetime DEFAULT NULL COMMENT ''审核时间'' AFTER audit_by');

-- 历史课程：管理员创建、免费、已通过
UPDATE learning_course
   SET author_id = 1
 WHERE author_id IS NULL;
UPDATE learning_course
   SET price = 0.00
 WHERE price IS NULL;
UPDATE learning_course
   SET audit_status = 'APPROVED'
 WHERE audit_status IS NULL OR audit_status = '';

SET @idx_exists = (SELECT COUNT(1) FROM information_schema.statistics
                    WHERE table_schema = database() AND table_name = 'learning_course'
                      AND index_name = 'idx_course_author');
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE learning_course ADD INDEX idx_course_author (author_id, del_flag)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists = (SELECT COUNT(1) FROM information_schema.statistics
                    WHERE table_schema = database() AND table_name = 'learning_course'
                      AND index_name = 'idx_course_audit');
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE learning_course ADD INDEX idx_course_audit (audit_status, status, del_flag)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

DROP PROCEDURE IF EXISTS add_course_mall_column;

-- ----------------------------
-- 课程购买关系
-- ----------------------------
CREATE TABLE IF NOT EXISTS learning_course_enrollment (
  enrollment_id bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id bigint NOT NULL COMMENT '用户ID',
  course_id bigint NOT NULL COMMENT '课程ID',
  order_id bigint DEFAULT NULL COMMENT '课程订单ID',
  source varchar(20) NOT NULL DEFAULT 'PURCHASE' COMMENT 'FREE/PURCHASE',
  create_time datetime DEFAULT NULL COMMENT '加入时间',
  PRIMARY KEY (enrollment_id),
  UNIQUE KEY uk_enrollment_user_course (user_id, course_id),
  KEY idx_enrollment_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程购买/加入关系';

-- ----------------------------
-- 卖家收益账户
-- ----------------------------
CREATE TABLE IF NOT EXISTS learning_user_account (
  user_id bigint NOT NULL COMMENT '用户ID',
  balance decimal(12,2) NOT NULL DEFAULT 0.00 COMMENT '可提现/收益余额（本轮只记账）',
  total_income decimal(12,2) NOT NULL DEFAULT 0.00 COMMENT '累计收入',
  create_time datetime DEFAULT NULL,
  update_time datetime DEFAULT NULL,
  PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收益账户';

-- ----------------------------
-- 用户资金流水
-- ----------------------------
CREATE TABLE IF NOT EXISTS learning_user_flow (
  flow_id bigint NOT NULL AUTO_INCREMENT,
  flow_no varchar(32) NOT NULL COMMENT '流水号',
  user_id bigint NOT NULL COMMENT '流水所属用户',
  order_id bigint DEFAULT NULL COMMENT '关联订单',
  biz_type varchar(30) NOT NULL COMMENT 'COURSE_PURCHASE/COURSE_INCOME',
  direction varchar(10) NOT NULL COMMENT 'OUT/IN',
  amount decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '金额',
  balance_before decimal(12,2) DEFAULT NULL COMMENT '余额前（卖家收入）',
  balance_after decimal(12,2) DEFAULT NULL COMMENT '余额后（卖家收入）',
  course_id bigint DEFAULT NULL,
  course_name varchar(100) DEFAULT NULL,
  counterparty_user_id bigint DEFAULT NULL COMMENT '对方用户',
  payment_method varchar(20) DEFAULT NULL COMMENT 'MOCK/OFFLINE',
  status varchar(20) NOT NULL DEFAULT 'SUCCESS',
  remark varchar(500) DEFAULT NULL,
  create_time datetime DEFAULT NULL,
  PRIMARY KEY (flow_id),
  UNIQUE KEY uk_flow_no (flow_no),
  UNIQUE KEY uk_flow_order_user_type (order_id, user_id, biz_type),
  KEY idx_flow_user (user_id, flow_id),
  KEY idx_flow_course (course_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户资金流水';

-- ----------------------------
-- 订单表增加卖家字段
-- ----------------------------
DROP PROCEDURE IF EXISTS add_order_seller_column;
DELIMITER //
CREATE PROCEDURE add_order_seller_column(IN p_column VARCHAR(64), IN p_definition VARCHAR(500))
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
         WHERE table_schema = database() AND table_name = 'learning_shop_order' AND column_name = p_column
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE learning_shop_order ADD COLUMN `', p_column, '` ', p_definition);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END//
DELIMITER ;

CALL add_order_seller_column('seller_id', 'bigint DEFAULT NULL COMMENT ''课程卖家用户ID'' AFTER order_type');
CALL add_order_seller_column('seller_name', 'varchar(64) DEFAULT NULL COMMENT ''课程卖家昵称'' AFTER seller_id');
DROP PROCEDURE IF EXISTS add_order_seller_column;

-- 自检
SELECT column_name, column_type, is_nullable, column_default
  FROM information_schema.columns
 WHERE table_schema = database() AND table_name = 'learning_course'
   AND column_name IN ('author_id','price','audit_status','audit_remark','audit_by','audit_time')
 ORDER BY ordinal_position;

SELECT table_name FROM information_schema.tables
 WHERE table_schema = database()
   AND table_name IN ('learning_course_enrollment','learning_user_account','learning_user_flow');
