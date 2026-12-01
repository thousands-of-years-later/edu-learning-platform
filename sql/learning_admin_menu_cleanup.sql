-- ----------------------------
-- 后台界面清理：隐藏若依默认入口
-- 保留「系统管理」（账号、角色、参数、通知、日志）
-- 隐藏「系统监控」「系统工具」「若依官网」，可重复执行
-- ----------------------------
SET NAMES utf8mb4;

-- 顶级入口
update sys_menu set visible = '1' where menu_id in (2, 3, 4);

-- 子菜单一并隐藏，避免通过角色授权树或直达链接露出
update sys_menu set visible = '1' where parent_id in (2, 3);

-- 管理员显示名从「若依」改为「管理员」
update sys_user set user_name = '管理员' where user_id = 1 and user_name = '若依';

-- 学习管理放第一位，系统管理挪到最后
update sys_menu set order_num = 1 where menu_id = 2026;
update sys_menu set order_num = 2 where menu_id = 2100;
update sys_menu set order_num = 9 where menu_id = 1;

-- 系统管理只保留日常运营需要的：用户、角色、通知公告、日志
-- 隐藏：菜单管理、部门管理、岗位管理、字典管理、参数设置
update sys_menu set visible = '1' where menu_id in (102, 103, 104, 105, 106);
update sys_menu set order_num = 3 where menu_id = 107;
update sys_menu set order_num = 4 where menu_id = 108;
