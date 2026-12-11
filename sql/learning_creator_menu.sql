-- ----------------------------
-- 后台角色拆分：普通用户只保留「创作者中心」
--
-- 目录：
--   创作者中心 → 我的课程 / 我的学习 / 我的订单 / 我的收益 / 个人资料
-- 普通用户保留课程新增、修改、删除、查看自己的课程；
-- 管理员继续保留完整后台。
--
-- 幂等；执行后重登录。
-- ----------------------------

SET NAMES utf8mb4;

-- 1、顶级目录
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '创作者中心', 0,
       (select IFNULL(MAX(order_num), 0) + 1 from sys_menu where parent_id = 0),
       '#', 'menuItem', 'M', '0', '1', '', 'fa fa-pencil-square-o', 'admin', sysdate(), '', null, '普通用户创作者中心'
  from dual
 where not exists (select 1 from sys_menu where menu_name = '创作者中心' and parent_id = 0);

SET @creatorMenuId := (SELECT menu_id FROM sys_menu WHERE menu_name = '创作者中心' AND parent_id = 0 LIMIT 1);

-- 2、菜单
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '我的课程', @creatorMenuId, 1, '/course/course', 'menuItem', 'C', '0', '1',
       'course:course:view', 'fa fa-book', 'admin', sysdate(), '', null, '我的课程（仅本人）'
  from dual
 where not exists (select 1 from sys_menu where parent_id = @creatorMenuId and menu_name = '我的课程' and menu_type = 'C');

-- 已执行过旧脚本的环境：恢复「我的课程」为仅本人入口
update sys_menu
   set url = '/course/course', remark = '我的课程（仅本人）'
 where parent_id = @creatorMenuId and menu_name = '我的课程' and menu_type = 'C';

-- 管理员「课程管理」走 /all；/course/course 留给「我的课程」，避免旧标签页串数据
update sys_menu
   set url = '/course/course/all'
 where perms = 'course:course:view' and menu_name = '课程管理' and menu_type = 'C';

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '我的学习', @creatorMenuId, 2, '/creator/learning', 'menuItem', 'C', '0', '1',
       'creator:learning:view', 'fa fa-graduation-cap', 'admin', sysdate(), '', null, '已购/已加入课程'
  from dual
 where not exists (select 1 from sys_menu where perms = 'creator:learning:view' and menu_type = 'C');

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '我的订单', @creatorMenuId, 3, '/creator/order', 'menuItem', 'C', '0', '1',
       'creator:order:view', 'fa fa-file-text-o', 'admin', sysdate(), '', null, '我的课程订单'
  from dual
 where not exists (select 1 from sys_menu where perms = 'creator:order:view' and menu_type = 'C');

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '我的收益', @creatorMenuId, 4, '/creator/income', 'menuItem', 'C', '0', '1',
       'creator:income:view', 'fa fa-money', 'admin', sysdate(), '', null, '我的卖课收入与流水'
  from dual
 where not exists (select 1 from sys_menu where perms = 'creator:income:view' and menu_type = 'C');

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '个人资料', @creatorMenuId, 5, '/system/user/profile', 'menuItem', 'C', '0', '1',
       '', 'fa fa-user', 'admin', sysdate(), '', null, '个人资料'
  from dual
 where not exists (select 1 from sys_menu where parent_id = @creatorMenuId and menu_name = '个人资料' and menu_type = 'C');

SET @learningMenuId := (SELECT menu_id FROM sys_menu WHERE perms = 'creator:learning:view' AND menu_type = 'C' LIMIT 1);
SET @orderMenuId := (SELECT menu_id FROM sys_menu WHERE perms = 'creator:order:view' AND menu_type = 'C' LIMIT 1);
SET @incomeMenuId := (SELECT menu_id FROM sys_menu WHERE perms = 'creator:income:view' AND menu_type = 'C' LIMIT 1);

-- 3、列表按钮
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '我的学习查询', @learningMenuId, 1, '#', 'menuItem', 'F', '0', '1', 'creator:learning:list', '#', 'admin', sysdate(), '', null, ''
  from dual where not exists (select 1 from sys_menu where perms = 'creator:learning:list');
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '我的订单查询', @orderMenuId, 1, '#', 'menuItem', 'F', '0', '1', 'creator:order:list', '#', 'admin', sysdate(), '', null, ''
  from dual where not exists (select 1 from sys_menu where perms = 'creator:order:list');
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '我的收益查询', @incomeMenuId, 1, '#', 'menuItem', 'F', '0', '1', 'creator:income:list', '#', 'admin', sysdate(), '', null, ''
  from dual where not exists (select 1 from sys_menu where perms = 'creator:income:list');

-- 4、清理 common 原有后台菜单：common 只保留创作者中心
delete rm
  from sys_role_menu rm
  join sys_role r on r.role_id = rm.role_id
 where r.role_key = 'common';

-- 5、授权 common：创作者中心目录 + 全部子菜单 + 课程写权限
insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r cross join sys_menu m
 where r.role_key = 'common'
   and (m.menu_id = @creatorMenuId
        or m.parent_id = @creatorMenuId
        or (m.menu_type = 'F' and m.perms in (
            'course:course:list', 'course:course:add',
            'course:course:edit', 'course:course:remove',
            'creator:learning:list', 'creator:order:list', 'creator:income:list'
        )));

-- 6、隐藏若依官网（所有角色）
update sys_menu set visible = '1' where menu_name = '若依官网' and parent_id = 0;

-- 7、自检
select m.menu_id, m.menu_name, m.parent_id, m.menu_type, m.perms
  from sys_role r
  join sys_role_menu rm on rm.role_id = r.role_id
  join sys_menu m on m.menu_id = rm.menu_id
 where r.role_key = 'common'
 order by m.parent_id, m.order_num, m.menu_id;
