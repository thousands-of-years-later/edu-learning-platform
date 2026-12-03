-- ----------------------------
-- 审核中心：课程审核 + 帖子审核合并
--
-- 目标：
--   1. 侧栏只保留一个「审核」入口，进入后同时看到课程和帖子；
--   2. 列表支持按内容类型（课程/帖子）和审核状态（待审核/已通过/已驳回）筛选；
--   3. 原有课程、帖子审核接口和权限保留，避免影响历史页面与接口调用；
--   4. 旧的「课程审核」「帖子审核」两个 C 菜单隐藏，不再重复出现在侧栏。
--
-- 前置：已执行 sql/learning_course_mall_menu.sql、sql/learning_post_audit.sql。
-- 幂等；执行后重启应用并重新登录（菜单/权限走 Shiro 缓存）。
-- ----------------------------

SET NAMES utf8mb4;

SET @learnMenuId := (SELECT menu_id FROM sys_menu WHERE menu_name = '学习管理' AND parent_id = 0 LIMIT 1);

-- 1、新统一菜单
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '审核', IFNULL(@learnMenuId, 0), 4, '/audit', 'menuItem', 'C', '0', '1',
       'audit:center:view', 'fa fa-check-square-o', 'admin', sysdate(), '', null, '课程与帖子统一审核入口'
  from dual
 where not exists (select 1 from sys_menu where perms = 'audit:center:view' and menu_type = 'C');

SET @centerMenuId := (SELECT menu_id FROM sys_menu WHERE perms = 'audit:center:view' AND menu_type = 'C' LIMIT 1);

-- 2、列表查询按钮权限
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '审核查询', @centerMenuId, 1, '#', 'menuItem', 'F', '0', '1',
       'audit:center:list', '#', 'admin', sysdate(), '', null, ''
  from dual
 where not exists (select 1 from sys_menu where perms = 'audit:center:list');

-- 3、隐藏旧的独立审核菜单（保留权限，接口与历史链接仍可用）
update sys_menu set visible = '1'
 where menu_type = 'C' and perms in ('course:audit:view', 'community:post:audit');

-- 4、授权：审核中心只给 admin；旧接口权限继续保留给 admin
insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r
  cross join sys_menu m
 where r.role_key = 'admin'
   and (m.menu_id in (@centerMenuId, @learnMenuId)
        or m.perms in ('audit:center:view', 'audit:center:list')
        or m.perms like 'course:audit:%'
        or m.perms = 'community:post:audit');

-- 5、收回 common 的审核中心/审核权限（如果历史误授）
delete rm from sys_role_menu rm
  join sys_role r on r.role_id = rm.role_id
  join sys_menu m on m.menu_id = rm.menu_id
 where r.role_key = 'common'
   and (m.perms in ('audit:center:view', 'audit:center:list')
        or m.perms like 'course:audit:%'
        or m.perms = 'community:post:audit');

-- 6、自检
select menu_id, menu_name, parent_id, order_num, url, menu_type, visible, perms
  from sys_menu
 where perms in ('audit:center:view', 'audit:center:list', 'course:audit:view', 'community:post:audit')
 order by menu_id;

select r.role_key, m.perms
  from sys_role_menu rm
  join sys_role r on r.role_id = rm.role_id
  join sys_menu m on m.menu_id = rm.menu_id
 where m.perms in ('audit:center:view', 'audit:center:list', 'course:audit:view', 'community:post:audit')
 order by r.role_key, m.perms;
-- 期望：admin 拥有全部 4 个权限；common 没有这些权限；旧 C 菜单 visible='1'
