-- ----------------------------
-- 付费商城 菜单与权限
--
-- 前置：先执行 sql/learning_mall.sql（商品/订单字段）。
-- 本脚本可重复执行；菜单/角色授权执行后需重启应用并重新登录。
--
-- 说明：
--   商品分类复用积分商城的分类表与页面（同一套商品分类），
--   商品管理、订单管理使用付费商城自己的菜单与权限。
-- ----------------------------

SET NAMES utf8mb4;

-- 1、一级目录：付费商城
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '付费商城', 0,
       (select IFNULL(MAX(order_num), 0) + 1 from sys_menu where parent_id = 0),
       '#', 'menuItem', 'M', '0', '1', '', 'fa fa-shopping-cart', 'admin', sysdate(), '', null, '付费商城（现金商品/订单）'
  from dual
 where not exists (select 1 from sys_menu where menu_name = '付费商城' and parent_id = 0);

SET @mallMenuId := (SELECT menu_id FROM sys_menu WHERE menu_name = '付费商城' AND parent_id = 0 LIMIT 1);

-- 2、菜单：商品分类（复用积分商城分类页面）、商品管理、订单管理
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '商品分类', @mallMenuId, 1, '/shop/category', 'menuItem', 'C', '0', '1',
       'shop:category:view', 'fa fa-tags', 'admin', sysdate(), '', null, '付费商城商品分类（共用分类表）'
  from dual
 where not exists (select 1 from sys_menu where parent_id = @mallMenuId and menu_name = '商品分类' and menu_type = 'C');

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '商品管理', @mallMenuId, 2, '/mall/product', 'menuItem', 'C', '0', '1',
       'mall:product:view', 'fa fa-gift', 'admin', sysdate(), '', null, '付费商城现金商品'
  from dual
 where not exists (select 1 from sys_menu where perms = 'mall:product:view' and menu_type = 'C');

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '订单管理', @mallMenuId, 3, '/mall/order', 'menuItem', 'C', '0', '1',
       'mall:order:view', 'fa fa-ticket', 'admin', sysdate(), '', null, '付费商城现金订单'
  from dual
 where not exists (select 1 from sys_menu where perms = 'mall:order:view' and menu_type = 'C');

SET @mallProductMenuId := (SELECT menu_id FROM sys_menu WHERE perms = 'mall:product:view' AND menu_type = 'C' LIMIT 1);
SET @mallOrderMenuId   := (SELECT menu_id FROM sys_menu WHERE perms = 'mall:order:view'   AND menu_type = 'C' LIMIT 1);

-- 3、按钮权限
insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select concat(b.menu_label, a.action_label), b.parent_id, a.order_num, '#', 'menuItem', 'F', '0', '1',
       concat(b.perm_prefix, ':', a.action), '#', 'admin', sysdate(), '', null, ''
  from (
        select '付费商品管理' as menu_label, @mallProductMenuId as parent_id, 'mall:product' as perm_prefix union all
        select '付费订单管理', @mallOrderMenuId, 'mall:order'
       ) b
  cross join (
        select '查询' as action_label, 'list' as action, 1 as order_num union all
        select '新增', 'add', 2 union all
        select '修改', 'edit', 3 union all
        select '删除', 'remove', 4 union all
        select '确认收款', 'pay', 5 union all
        select '发货', 'ship', 6 union all
        select '完成', 'complete', 7 union all
        select '取消', 'cancel', 8
       ) a
  left join sys_menu m on m.perms = concat(b.perm_prefix, ':', a.action)
 where m.menu_id is null
   and ((b.perm_prefix = 'mall:product' and a.action in ('list','add','edit','remove'))
        or (b.perm_prefix = 'mall:order' and a.action in ('list','pay','ship','complete','cancel')));

-- 4、角色授权
insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r
  cross join sys_menu m
 where r.role_key = 'admin'
   and (m.menu_id = @mallMenuId
        or m.perms like 'mall:%'
        or (m.parent_id = @mallMenuId and m.perms = 'shop:category:view'));

insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r
  cross join sys_menu m
 where r.role_key = 'common'
   and (m.menu_id = @mallMenuId
        or m.perms in ('mall:product:view', 'mall:product:list',
                       'shop:category:view', 'shop:category:list'));

delete rm
  from sys_role_menu rm
  join sys_role r on r.role_id = rm.role_id
  join sys_menu m on m.menu_id = rm.menu_id
 where r.role_key = 'common'
   and (m.perms like 'mall:%' or (m.parent_id = @mallMenuId and m.perms = 'shop:category:view'))
   and m.perms not in ('mall:product:view', 'mall:product:list',
                       'shop:category:view', 'shop:category:list');

-- 5、自检
select menu_id, menu_name, parent_id, order_num, url, menu_type, perms
  from sys_menu
 where menu_id = @mallMenuId or perms like 'mall:%' or (parent_id = @mallMenuId)
 order by parent_id, order_num, menu_id;

select r.role_key, count(1) as mall_menu_count
  from sys_role_menu rm
  join sys_role r on r.role_id = rm.role_id
  join sys_menu m on m.menu_id = rm.menu_id
 where m.menu_id = @mallMenuId or m.perms like 'mall:%'
 group by r.role_key;
