-- ----------------------------
-- 付费商城（现金商品 / 现金订单）数据库迁移
--
-- 复用 shopping 模块已有商品表与订单表：
--   learning_shop_product  增加 sale_mode / cash_price
--   learning_shop_order    升级为统一订单表（POINTS / CASH）
--
-- 本脚本可重复执行；只加列/索引/回填，不删数据。
-- 执行前请备份开发库，再执行 sql/learning_mall_menu.sql。
-- ----------------------------

SET NAMES utf8mb4;

-- ----------------------------
-- 1、商品表扩展
-- ----------------------------
DROP PROCEDURE IF EXISTS add_shop_column;
DELIMITER //
CREATE PROCEDURE add_shop_column(IN p_table VARCHAR(64), IN p_column VARCHAR(64), IN p_definition VARCHAR(500))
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

CALL add_shop_column('learning_shop_product', 'sale_mode', 'varchar(16) NOT NULL DEFAULT ''POINTS'' COMMENT ''售卖方式：POINTS积分 CASH现金'' AFTER category_id');
CALL add_shop_column('learning_shop_product', 'cash_price', 'decimal(10,2) DEFAULT NULL COMMENT ''现金售价'' AFTER points_price');

-- 积分商品历史数据默认 POINTS
UPDATE learning_shop_product SET sale_mode = 'POINTS' WHERE sale_mode IS NULL OR sale_mode = '';

-- 允许现金商品 points_price = 0（现金商品不使用积分）
ALTER TABLE learning_shop_product MODIFY COLUMN points_price INT NOT NULL DEFAULT 0 COMMENT '兑换所需积分（现金商品为0）';

DROP PROCEDURE IF EXISTS add_shop_column;

-- 商品表索引：按售卖方式筛选
SET @idx_exists = (SELECT COUNT(1) FROM information_schema.statistics
                    WHERE table_schema = database() AND table_name = 'learning_shop_product'
                      AND index_name = 'idx_shop_product_sale_mode');
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE learning_shop_product ADD INDEX idx_shop_product_sale_mode (sale_mode, status, del_flag, order_num)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 2、订单表扩展为统一订单表
-- ----------------------------
DROP PROCEDURE IF EXISTS add_order_column;
DELIMITER //
CREATE PROCEDURE add_order_column(IN p_column VARCHAR(64), IN p_definition VARCHAR(500))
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

CALL add_order_column('order_no', 'varchar(32) DEFAULT NULL COMMENT ''统一业务订单号'' AFTER order_id');
CALL add_order_column('order_type', 'varchar(16) NOT NULL DEFAULT ''POINTS'' COMMENT ''POINTS积分 CASH现金'' AFTER order_no');
CALL add_order_column('order_status', 'varchar(20) NOT NULL DEFAULT ''COMPLETED'' COMMENT ''订单状态'' AFTER order_type');
CALL add_order_column('product_source', 'varchar(16) NOT NULL DEFAULT ''SHOP'' COMMENT ''SHOP积分商品 MALL现金商品'' AFTER product_id');
CALL add_order_column('pay_amount', 'decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT ''现金金额'' AFTER points_cost');
CALL add_order_column('quantity', 'int NOT NULL DEFAULT 1 COMMENT ''数量'' AFTER pay_amount');
CALL add_order_column('payment_method', 'varchar(20) DEFAULT NULL COMMENT ''POINTS/MOCK/OFFLINE'' AFTER quantity');
CALL add_order_column('address_id', 'bigint DEFAULT NULL COMMENT ''收货地址ID'' AFTER payment_method');
CALL add_order_column('receiver_name', 'varchar(30) DEFAULT NULL COMMENT ''收货人快照'' AFTER address_id');
CALL add_order_column('receiver_phone', 'varchar(20) DEFAULT NULL COMMENT ''手机号快照'' AFTER receiver_name');
CALL add_order_column('receiver_address', 'varchar(255) DEFAULT NULL COMMENT ''地址快照'' AFTER receiver_phone');
CALL add_order_column('shipping_company', 'varchar(50) DEFAULT NULL COMMENT ''快递公司'' AFTER receiver_address');
CALL add_order_column('tracking_no', 'varchar(64) DEFAULT NULL COMMENT ''快递单号'' AFTER shipping_company');
CALL add_order_column('pay_time', 'datetime DEFAULT NULL COMMENT ''支付时间'' AFTER tracking_no');
CALL add_order_column('ship_time', 'datetime DEFAULT NULL COMMENT ''发货时间'' AFTER pay_time');
CALL add_order_column('finish_time', 'datetime DEFAULT NULL COMMENT ''完成时间'' AFTER ship_time');
CALL add_order_column('cancel_time', 'datetime DEFAULT NULL COMMENT ''取消时间'' AFTER finish_time');
CALL add_order_column('update_time', 'datetime DEFAULT NULL COMMENT ''更新时间'' AFTER cancel_time');
CALL add_order_column('remark', 'varchar(500) DEFAULT NULL COMMENT ''备注'' AFTER update_time');

-- 现金订单没有兑换码；积分订单保留
ALTER TABLE learning_shop_order MODIFY COLUMN redemption_code VARCHAR(32) NULL COMMENT '兑换码（积分订单）';
ALTER TABLE learning_shop_order MODIFY COLUMN points_cost INT NOT NULL DEFAULT 0 COMMENT '消耗积分（现金订单为0）';

-- 历史兑换记录回填为积分订单
UPDATE learning_shop_order
   SET order_type = 'POINTS',
       order_status = 'COMPLETED',
       product_source = 'SHOP',
       payment_method = 'POINTS',
       pay_amount = 0,
       quantity = 1,
       order_no = CONCAT('P', order_id)
 WHERE order_no IS NULL OR order_no = '';

DROP PROCEDURE IF EXISTS add_order_column;

-- 订单号唯一索引（先回填再建）
SET @idx_exists = (SELECT COUNT(1) FROM information_schema.statistics
                    WHERE table_schema = database() AND table_name = 'learning_shop_order'
                      AND index_name = 'uk_shop_order_no');
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE learning_shop_order ADD UNIQUE INDEX uk_shop_order_no (order_no)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists = (SELECT COUNT(1) FROM information_schema.statistics
                    WHERE table_schema = database() AND table_name = 'learning_shop_order'
                      AND index_name = 'idx_shop_order_type_status');
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE learning_shop_order ADD INDEX idx_shop_order_type_status (order_type, order_status, order_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists = (SELECT COUNT(1) FROM information_schema.statistics
                    WHERE table_schema = database() AND table_name = 'learning_shop_order'
                      AND index_name = 'idx_shop_order_user_type');
SET @ddl = IF(@idx_exists = 0,
    'ALTER TABLE learning_shop_order ADD INDEX idx_shop_order_user_type (user_id, order_type, order_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 3、自检
-- ----------------------------
SELECT column_name, column_type, is_nullable, column_default
  FROM information_schema.columns
 WHERE table_schema = database()
   AND table_name IN ('learning_shop_product', 'learning_shop_order')
   AND column_name IN ('sale_mode', 'cash_price', 'order_no', 'order_type', 'order_status',
                       'pay_amount', 'quantity', 'payment_method', 'receiver_name', 'tracking_no')
 ORDER BY table_name, ordinal_position;

SELECT order_type, order_status, COUNT(1) AS rows_count
  FROM learning_shop_order
 GROUP BY order_type, order_status;
-- 期望：历史数据为 POINTS / COMPLETED
