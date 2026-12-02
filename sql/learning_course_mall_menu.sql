-- ----------------------------
-- 课程商城菜单与权限
--
-- 1) 所有登录用户（common）可创建/维护自己的课程
-- 2) 管理员新增课程审核
-- 3) 原“付费商城”改为“课程商城”，保留订单菜单，新增收益流水
-- 4) 隐藏实物商品管理/商品分类菜单
--
-- 前置：sql/learning_course_mall.sql。
-- 幂等；执行后重启并重新登录。
-- ----------------------------

SET NAMES utf8mb4;

SET @learnMenuId := (SELECT menu_id FROM sys_menu WHERE menu_name = '学习管理' AND parent_id = 0 LIMIT 1);

-- 课程审核菜单（管理员）
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '课程审核', @learnMenuId, 4, '/course/audit', 'menuItem', 'C', '0', '1',
       'course:audit:view', 'fa fa-check-square-o', 'admin', sysdate(), '', null, '管理员审核用户上传的课程'
  from dual
 where not exists (select 1 from sys_menu where perms = 'course:audit:view' and menu_type = 'C');

SET @auditMenuId := (SELECT menu_id FROM sys_menu WHERE perms = 'course:audit:view' AND menu_type = 'C' LIMIT 1);

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select concat('课程审核', a.action_label), @auditMenuId, a.order_num, '#', 'menuItem', 'F', '0', '1',
       concat('course:audit:', a.action), '#', 'admin', sysdate(), '', null, ''
  from (
        select '查询' as action_label, 'list' as action, 1 as order_num union all
        select '通过', 'approve', 2 union all
        select '驳回', 'reject', 3
       ) a
  left join sys_menu m on m.perms = concat('course:audit:', a.action)
 where m.menu_id is null;

insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r cross join sys_menu m
 where r.role_key = 'admin' and m.perms like 'course:audit:%';

-- 所有用户都能创建课程（课程管理写权限给 common）
insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r cross join sys_menu m
 where r.role_key = 'common'
   and m.perms in ('course:course:add', 'course:course:edit', 'course:course:remove');

-- 原“付费商城”改名“课程商城”
update sys_menu set menu_name = '课程商城', icon = 'fa fa-graduation-cap', remark = '课程商城（课程订单/收益流水）'
 where menu_name = '付费商城' and parent_id = 0;

SET @mallMenuId := (SELECT menu_id FROM sys_menu WHERE menu_name = '课程商城' AND parent_id = 0 LIMIT 1);

-- 隐藏实物商品菜单，保留订单管理并改名
UPDATE sys_menu SET visible = '1'
 WHERE parent_id = @mallMenuId AND menu_name IN ('商品分类', '商品管理');

UPDATE sys_menu SET menu_name = '课程订单', url = '/mall/courseorder', perms = 'mall:order:view', remark = '课程商城订单'
 WHERE parent_id = @mallMenuId AND menu_name = '订单管理';

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '收益流水', @mallMenuId, 4, '/mall/flow', 'menuItem', 'C', '0', '1',
       'mall:flow:view', 'fa fa-list-alt', 'admin', sysdate(), '', null, '课程收入/购买流水'
  from dual
 where not exists (select 1 from sys_menu where perms = 'mall:flow:view' and menu_type = 'C');

SET @flowMenuId := (SELECT menu_id FROM sys_menu WHERE perms = 'mall:flow:view' AND menu_type = 'C' LIMIT 1);

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '收益流水查询', @flowMenuId, 1, '#', 'menuItem', 'F', '0', '1',
       'mall:flow:list', '#', 'admin', sysdate(), '', null, ''
  from dual
 where not exists (select 1 from sys_menu where perms = 'mall:flow:list');

insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r cross join sys_menu m
 where r.role_key = 'admin'
   and (m.menu_id = @mallMenuId or m.perms like 'mall:%' or m.perms like 'course:audit:%');

-- 所有用户：课程创建/维护 + 课程商城只读入口
insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r cross join sys_menu m
 where r.role_key = 'common'
   and (m.perms in ('course:course:view','course:course:list','course:course:add','course:course:edit','course:course:remove')
        or (m.menu_id = @learnMenuId and @learnMenuId is not null));

-- 收回 common 的课程审核
delete rm from sys_role_menu rm
  join sys_role r on r.role_id = rm.role_id
  join sys_menu m on m.menu_id = rm.menu_id
 where r.role_key = 'common' and m.perms like 'course:audit:%';

select menu_id, menu_name, parent_id, url, menu_type, visible, perms
  from sys_menu
 where menu_name in ('课程审核','课程商城','课程订单','收益流水')
    or perms like 'course:audit:%'
    or perms like 'mall:flow:%'
 order by menu_id;
