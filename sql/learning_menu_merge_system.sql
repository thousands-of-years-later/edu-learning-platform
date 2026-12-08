-- ----------------------------
-- 后台菜单调整：类别管理（帖子类别 + 话题）归入学习管理
--
-- 变更内容：
--   1. 原「社区类别」/「帖子类别」改名为「类别管理」，挂回「学习管理」；
--      该页面内部用页签合并「帖子类别」和「话题管理」。
--   2. 原「话题管理」独立菜单隐藏，不再出现在学习管理下；
--      权限 community:topic:* 仍保留，供合并页的话题页签使用。
--   3. 「协议管理」「违禁词管理」保留在「系统管理」。
--
-- 可重复执行。
-- ----------------------------

SET NAMES utf8mb4;
START TRANSACTION;

UPDATE sys_menu
   SET menu_name = '类别管理',
       parent_id = 2026,
       order_num = 10,
       icon = 'fa fa-tags',
       update_by = 'admin',
       update_time = NOW()
 WHERE menu_id = 2028;

UPDATE sys_menu
   SET parent_id = 2026,
       order_num = 20,
       visible = '1',
       update_by = 'admin',
       update_time = NOW()
 WHERE menu_id = 2069;

UPDATE sys_menu
   SET parent_id = 1,
       order_num = 11,
       update_by = 'admin',
       update_time = NOW()
 WHERE menu_id = 2119;

UPDATE sys_menu
   SET parent_id = 1,
       order_num = 12,
       update_by = 'admin',
       update_time = NOW()
 WHERE menu_id = 2128;

COMMIT;

SELECT menu_id, menu_name, parent_id, order_num, url, visible, perms, icon
  FROM sys_menu
 WHERE menu_id IN (2028, 2069, 2119, 2128)
 ORDER BY parent_id, order_num, menu_id;
