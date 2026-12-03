-- ----------------------------
-- 课程类别三级目录（学科领域 → 专业方向 → 课程模块）
--
-- 适用：已经执行过 sql/learning_category.sql 的库。
-- 幂等：可重复执行；不会重复插入根节点/二级节点，也不会重复迁移旧课程类别。
--
-- 迁移策略：
--   1) 新增 parent_id、level 字段和父子索引；
--   2) 建立「信息技术」一级节点；
--   3) 建立「编程开发 / 数据与存储 / 后端与架构 / 网络与运维」四个二级节点；
--   4) 复用现有 5 个课程类别作为三级叶子并挂到对应二级下：
--        java(101)       -> 编程开发 / Java
--        mysql(103)      -> 数据与存储 / MySQL
--        redis(105)      -> 数据与存储 / Redis
--        kafka(107)      -> 后端与架构 / 消息队列
--        计算机网络(109) -> 网络与运维 / 计算机网络
--     课程本身不改 category_id，迁移后自然挂到三级叶子。
--   5) 其他学科（经济管理、语言学习等）先不建空分支，有课程时由管理员在后台新增。
--
-- 执行：
--   mysql --default-character-set=utf8mb4 -h<host> -P3306 -u<user> -p learning_platform < sql/learning_category_tree.sql
-- ----------------------------

SET NAMES utf8mb4;

-- ----------------------------
-- 1、字段与索引（已存在则跳过）
-- ----------------------------
SET @col_exists := (SELECT COUNT(1) FROM information_schema.columns
                     WHERE table_schema = database() AND table_name = 'learning_category'
                       AND column_name = 'parent_id');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE learning_category ADD COLUMN parent_id BIGINT(20) NOT NULL DEFAULT 0 COMMENT ''父级类别ID，0为一级'' AFTER category_type',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists := (SELECT COUNT(1) FROM information_schema.columns
                     WHERE table_schema = database() AND table_name = 'learning_category'
                       AND column_name = 'level');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE learning_category ADD COLUMN `level` TINYINT(4) NOT NULL DEFAULT 1 COMMENT ''层级：1一级 2二级 3三级'' AFTER parent_id',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists := (SELECT COUNT(1) FROM information_schema.statistics
                     WHERE table_schema = database() AND table_name = 'learning_category'
                       AND index_name = 'idx_category_parent');
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE learning_category ADD INDEX idx_category_parent (category_type, parent_id, del_flag)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 老数据兜底：没有父级的课程类别先视为一级
UPDATE learning_category
   SET parent_id = 0, `level` = 1
 WHERE category_type = 'course' AND (parent_id IS NULL OR parent_id = 0) AND `level` IS NULL;

-- ----------------------------
-- 2、一级：信息技术
-- ----------------------------
INSERT INTO learning_category
    (category_name, category_type, parent_id, `level`, order_num, status, del_flag, create_by, create_time, remark)
SELECT '信息技术', 'course', 0, 1, 1, '0', '0', 'admin', SYSDATE(), '课程三级目录-学科领域'
  FROM DUAL
 WHERE NOT EXISTS (
       SELECT 1 FROM learning_category
        WHERE category_type = 'course' AND parent_id = 0 AND category_name = '信息技术' AND del_flag = '0'
       );

SET @it_id := (SELECT category_id FROM learning_category
                WHERE category_type = 'course' AND parent_id = 0 AND category_name = '信息技术' AND del_flag = '0'
                LIMIT 1);

-- ----------------------------
-- 3、二级：专业方向
-- ----------------------------
INSERT INTO learning_category
    (category_name, category_type, parent_id, `level`, order_num, status, del_flag, create_by, create_time, remark)
SELECT '编程开发', 'course', @it_id, 2, 1, '0', '0', 'admin', SYSDATE(), '课程三级目录-专业方向'
  FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM learning_category
                    WHERE category_type = 'course' AND parent_id = @it_id AND category_name = '编程开发' AND del_flag = '0');

INSERT INTO learning_category
    (category_name, category_type, parent_id, `level`, order_num, status, del_flag, create_by, create_time, remark)
SELECT '数据与存储', 'course', @it_id, 2, 2, '0', '0', 'admin', SYSDATE(), '课程三级目录-专业方向'
  FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM learning_category
                    WHERE category_type = 'course' AND parent_id = @it_id AND category_name = '数据与存储' AND del_flag = '0');

INSERT INTO learning_category
    (category_name, category_type, parent_id, `level`, order_num, status, del_flag, create_by, create_time, remark)
SELECT '后端与架构', 'course', @it_id, 2, 3, '0', '0', 'admin', SYSDATE(), '课程三级目录-专业方向'
  FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM learning_category
                    WHERE category_type = 'course' AND parent_id = @it_id AND category_name = '后端与架构' AND del_flag = '0');

INSERT INTO learning_category
    (category_name, category_type, parent_id, `level`, order_num, status, del_flag, create_by, create_time, remark)
SELECT '网络与运维', 'course', @it_id, 2, 4, '0', '0', 'admin', SYSDATE(), '课程三级目录-专业方向'
  FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM learning_category
                    WHERE category_type = 'course' AND parent_id = @it_id AND category_name = '网络与运维' AND del_flag = '0');

SET @dev_id := (SELECT category_id FROM learning_category
                 WHERE category_type = 'course' AND parent_id = @it_id AND category_name = '编程开发' AND del_flag = '0' LIMIT 1);
SET @data_id := (SELECT category_id FROM learning_category
                 WHERE category_type = 'course' AND parent_id = @it_id AND category_name = '数据与存储' AND del_flag = '0' LIMIT 1);
SET @arch_id := (SELECT category_id FROM learning_category
                 WHERE category_type = 'course' AND parent_id = @it_id AND category_name = '后端与架构' AND del_flag = '0' LIMIT 1);
SET @ops_id := (SELECT category_id FROM learning_category
                 WHERE category_type = 'course' AND parent_id = @it_id AND category_name = '网络与运维' AND del_flag = '0' LIMIT 1);

-- ----------------------------
-- 4、旧课程类别平移为三级叶子
--    只处理当前仍挂在一级根上的旧类别，重复执行时不会再次改名/搬动。
-- ----------------------------
UPDATE learning_category
   SET category_name = 'Java', parent_id = @dev_id, `level` = 3, order_num = 1
 WHERE category_type = 'course' AND del_flag = '0'
   AND parent_id = 0 AND LOWER(category_name) = 'java';

UPDATE learning_category
   SET category_name = 'MySQL', parent_id = @data_id, `level` = 3, order_num = 1
 WHERE category_type = 'course' AND del_flag = '0'
   AND parent_id = 0 AND LOWER(category_name) = 'mysql';

UPDATE learning_category
   SET category_name = 'Redis', parent_id = @data_id, `level` = 3, order_num = 2
 WHERE category_type = 'course' AND del_flag = '0'
   AND parent_id = 0 AND LOWER(category_name) = 'redis';

UPDATE learning_category
   SET category_name = '消息队列', parent_id = @arch_id, `level` = 3, order_num = 1
 WHERE category_type = 'course' AND del_flag = '0'
   AND parent_id = 0 AND LOWER(category_name) = 'kafka';

UPDATE learning_category
   SET category_name = '计算机网络', parent_id = @ops_id, `level` = 3, order_num = 1
 WHERE category_type = 'course' AND del_flag = '0'
   AND parent_id = 0 AND category_name = '计算机网络';

-- 其余仍在一级的课程类别保持一级，防止历史脏数据出现 level 与 parent 不一致
UPDATE learning_category
   SET `level` = 1
 WHERE category_type = 'course' AND parent_id = 0 AND (`level` IS NULL OR `level` <> 1);

-- ----------------------------
-- 5、有管理员权限的角色可以新增课程类别
--    admin 角色已由 learning_category_menu.sql 授权；这里再兜一次底，幂等。
-- ----------------------------
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
  FROM sys_role r
 CROSS JOIN sys_menu m
 WHERE r.role_key = 'admin'
   AND m.perms LIKE 'course:category:%';

-- ----------------------------
-- 6、自检
-- ----------------------------
SELECT c.category_id, c.category_name, c.parent_id, c.`level`, c.order_num, c.status,
       p.category_name AS parent_name
  FROM learning_category c
  LEFT JOIN learning_category p ON p.category_id = c.parent_id
 WHERE c.category_type = 'course' AND c.del_flag = '0'
 ORDER BY c.`level`, c.parent_id, c.order_num, c.category_id;

SELECT c.course_id, c.course_name, c.category_id, cat.category_name, cat.`level`
  FROM learning_course c
  LEFT JOIN learning_category cat ON cat.category_id = c.category_id
 WHERE c.del_flag = '0'
 ORDER BY c.course_id;
