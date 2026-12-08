-- ----------------------------
-- 课程类别删除申请 + 管理员审核
--
-- 背景：
--   非管理员不能直接删除课程类别，只能提交删除申请；
--   管理员在「学习管理 → 审核」中通过/驳回，通过后才执行逻辑删除。
--
-- 规则：
--   1. 普通用户只能申请删除自己创建的三级叶子类别；
--   2. 类别下不能有子类别，也不能有关联课程；
--   3. 同一类别只允许存在一条待审核申请；
--   4. 管理员审核通过时重新执行删除校验，防止申请后新增子类或课程。
--
-- 前置：已执行 sql/learning_category.sql、sql/learning_category_tree.sql、
--       sql/learning_audit_center.sql。
-- 本脚本可重复执行（幂等）。
-- 执行后需重启应用并重新登录（权限/菜单走 Shiro 缓存）。
-- ----------------------------

SET NAMES utf8mb4;

-- ----------------------------
-- 1、删除申请表
-- ----------------------------
create table if not exists learning_category_delete_request (
  request_id      bigint(20)   not null auto_increment comment '申请ID',
  category_id     bigint(20)   not null                comment '类别ID',
  category_name   varchar(50)  not null                comment '类别名称快照',
  category_path   varchar(255) default ''              comment '类别完整路径快照',
  category_type   varchar(20)  not null default 'course' comment '类别类型',
  requester_id    bigint(20)   not null                comment '申请人ID',
  requester_name  varchar(64)  not null                comment '申请人账号',
  apply_reason    varchar(500) not null                comment '申请删除原因',
  audit_status    varchar(20)  not null default 'PENDING' comment '审核状态 PENDING/APPROVED/REJECTED',
  audit_by        varchar(64)  default null            comment '审核人',
  audit_time      datetime     default null            comment '审核时间',
  audit_remark    varchar(500) default null            comment '审核备注/驳回原因',
  create_time     datetime     default null            comment '申请时间',
  primary key (request_id),
  key idx_category_request_status (category_type, category_id, audit_status),
  key idx_request_status_time (audit_status, create_time)
) engine=innodb auto_increment=1 comment='课程类别删除申请表';

-- ----------------------------
-- 2、权限：申请 + 审核
--    F 行只授权限，不产生侧边栏菜单。
-- ----------------------------
SET @catMenuId := (SELECT menu_id FROM sys_menu
                    WHERE perms = 'course:category:view' AND menu_type = 'C' LIMIT 1);

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '课程类别删除申请', IFNULL(@catMenuId, 0), 10, '#', 'menuItem', 'F', '0', '1',
       'course:category:remove:request', '#', 'admin', sysdate(), '', null, '非管理员提交类别删除申请'
  from dual
 where not exists (select 1 from sys_menu where perms = 'course:category:remove:request');

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select '课程类别删除审核', IFNULL(@catMenuId, 0), 11, '#', 'menuItem', 'F', '0', '1',
       'course:category:remove:audit', '#', 'admin', sysdate(), '', null, '管理员在审核中心通过或驳回类别删除申请'
  from dual
 where not exists (select 1 from sys_menu where perms = 'course:category:remove:audit');

-- ----------------------------
-- 3、授权
--    非管理员：可进入类别页 + 可提交申请；不授予直接删除和审核权限。
--    管理员：授予审核权限。
-- ----------------------------
SET @learnMenuId := (SELECT parent_id FROM sys_menu WHERE menu_id = @catMenuId LIMIT 1);

insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r
  cross join sys_menu m
 where r.role_key <> 'admin'
   and m.perms = 'course:category:remove:request';

insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r
  cross join sys_menu m
 where r.role_key <> 'admin'
   and m.menu_id in (@catMenuId, @learnMenuId);

insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r
  cross join sys_menu m
 where r.role_key = 'admin'
   and m.perms = 'course:category:remove:audit';

-- ----------------------------
-- 4、自检
-- ----------------------------
select request_id, category_id, category_name, requester_name, audit_status, create_time
  from learning_category_delete_request
 order by request_id desc
 limit 10;

select menu_id, menu_name, parent_id, menu_type, perms
  from sys_menu
 where perms in ('course:category:remove:request', 'course:category:remove:audit')
 order by menu_id;

select r.role_key, m.perms
  from sys_role_menu rm
  join sys_role r on r.role_id = rm.role_id
  join sys_menu m on m.menu_id = rm.menu_id
 where m.perms in ('course:category:remove:request', 'course:category:remove:audit')
 order by r.role_key, m.perms;
-- 期望：admin 有 audit；非 admin 角色有 request；没有任何角色同时拿到 remove:audit 和直接 remove
