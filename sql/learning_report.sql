-- ----------------------------
-- 举报（帖子 / 评论）建表、字典、评论隐藏列、后台权限
--
-- 业务链路：
--   用户在小程序举报帖子或评论（POST /api/v1/report/post、/api/v1/report/comment）
--   → 写入 learning_report（status=0 待处理）
--   → 管理员在「审核 → 举报审核」处理（/audit/report）
--   → 通过：帖子置 status='2' 已下架 / 评论置 status='1' 违规隐藏，并通知作者
--   → 驳回：只记录处理结果，内容不动
--
-- 为什么一张表管帖子和评论：
--   两者的处理动作、状态流转、通知文案完全一致，只差一个 target_type；
--   分两张表会让后台审核页、重复举报校验、统计都写两遍。
--
-- 为什么评论加 status 而不是直接逻辑删除：
--   del_flag=2 是「内容没了」，status='1' 是「内容违规、对外不可见但仍在库」。
--   申诉、复核、误判回滚都要看原文，删掉之后只能翻 binlog。
--
-- 前置条件：已执行 sql/learning_post.sql、sql/learning_comment.sql、sql/learning_audit_center.sql。
-- 本脚本可重复执行（幂等）。
--
-- 执行方式：
--   mysql --default-character-set=utf8mb4 -h43.142.9.214 -P3306 -uedu_dev_03 -p learning_platform < sql/learning_report.sql
--
-- 注意：菜单/权限在登录时进 Shiro 缓存，执行完需要【重启应用并重新登录】。
-- ----------------------------

SET NAMES utf8mb4;

-- ----------------------------
-- 1、举报表
-- ----------------------------
create table if not exists learning_report (
  report_id      bigint(20)   not null auto_increment comment '举报ID',
  target_type    char(1)      not null                comment '被举报对象类型（1帖子 2评论）',
  target_id      bigint(20)   not null                comment '被举报对象ID（帖子ID / 评论ID）',
  reporter_id    bigint(20)   not null                comment '举报人用户ID（逻辑关联 sys_user.user_id）',
  reason_code    varchar(8)   not null                comment '举报原因编码（字典 report_reason）',
  reason_text    varchar(50)  not null                comment '举报原因文案快照（字典改词不影响历史记录）',
  detail         varchar(200) default null            comment '补充说明（选填，最长200字）',
  status         char(1)      default '0'             comment '处理状态（0待处理 1举报成立 2已驳回）',
  handle_user_id bigint(20)   default null            comment '处理人用户ID（逻辑关联 sys_user.user_id）',
  handle_time    datetime     default null            comment '处理时间',
  handle_remark  varchar(200) default null            comment '处理备注',
  create_time    datetime     default null            comment '举报时间',
  primary key (report_id),
  unique key uk_reporter_target (reporter_id, target_type, target_id),
  key idx_status_time (status, create_time),
  key idx_target (target_type, target_id, status)
) engine=innodb auto_increment=1000 comment = '帖子/评论举报表';

-- ----------------------------
-- 2、评论加隐藏状态（0正常 1违规隐藏）
--    MySQL 不支持 add column if not exists，用 information_schema 判断后动态执行
-- ----------------------------
SET @ddl := (select if(count(*) = 0,
  'alter table learning_comment add column status char(1) default ''0'' comment ''状态（0正常 1违规隐藏）'' after content',
  'select 1')
  from information_schema.columns
 where table_schema = database() and table_name = 'learning_comment' and column_name = 'status');
prepare stmt from @ddl;
execute stmt;
deallocate prepare stmt;

-- 列表/计数都要按 status 过滤，补一个 (目标, 状态, 删除) 的联合索引
SET @idx := (select if(count(*) = 0,
  'alter table learning_comment add index idx_target_status (target_type, target_id, status, del_flag)',
  'select 1')
  from information_schema.statistics
 where table_schema = database() and table_name = 'learning_comment' and index_name = 'idx_target_status');
prepare stmt from @idx;
execute stmt;
deallocate prepare stmt;

-- ----------------------------
-- 3、举报原因字典（后台可维护，客户端由 GET /api/v1/report/reasons 读取）
-- ----------------------------
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
select '举报原因', 'report_reason', '0', 'admin', sysdate(), '帖子/评论举报原因'
  from dual
 where not exists (select 1 from sys_dict_type where dict_type = 'report_reason');

insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select a.sort, a.label, a.val, 'report_reason', '', '', 'N', '0', 'admin', sysdate(), ''
  from (
        select 1 as sort, '广告引流'   as label, '1' as val union all
        select 2,         '色情低俗',        '2' union all
        select 3,         '辱骂引战',        '3' union all
        select 4,         '虚假欺诈',        '4' union all
        select 5,         '违法违规',        '5' union all
        select 6,         '侵权抄袭',        '6' union all
        select 7,         '侵犯隐私',        '7' union all
        select 8,         '无关内容',        '8' union all
        select 9,         '其他',            '9'
       ) a
  left join sys_dict_data d on d.dict_type = 'report_reason' and d.dict_value = a.val
 where d.dict_code is null;

-- ----------------------------
-- 4、后台按钮权限（挂在「审核」菜单下，不新增侧栏入口）
-- ----------------------------
SET @auditMenuId := (select menu_id from sys_menu where perms = 'audit:center:view' and menu_type = 'C' limit 1);

insert into sys_menu (menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, update_by, update_time, remark)
select concat('举报', a.action_label), ifnull(@auditMenuId, 0), a.order_num, '#', 'menuItem', 'F', '0', '1',
       concat('audit:report:', a.action), '#', 'admin', sysdate(), '', null, '举报审核按钮权限'
  from (
        select '审核查看' as action_label, 'view'   as action, 10 as order_num union all
        select '审核查询',                'list',           11 union all
        select '审核处理',                'handle',         12
       ) a
  left join sys_menu m on m.perms = concat('audit:report:', a.action)
 where m.menu_id is null;

-- 历史执行可能插成 parent_id=0，挂回审核菜单
update sys_menu set parent_id = @auditMenuId
 where menu_type = 'F' and perms like 'audit:report:%' and parent_id <> ifnull(@auditMenuId, 0);

-- ----------------------------
-- 5、角色授权（只给 admin，与审核中心一致）
-- ----------------------------
insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
  from sys_role r
  cross join sys_menu m
 where r.role_key = 'admin'
   and m.perms in ('audit:report:view', 'audit:report:list', 'audit:report:handle');

delete rm from sys_role_menu rm
  join sys_role r on r.role_id = rm.role_id
  join sys_menu m on m.menu_id = rm.menu_id
 where r.role_key = 'common'
   and m.perms in ('audit:report:view', 'audit:report:list', 'audit:report:handle');

-- ----------------------------
-- 6、自检
-- ----------------------------
select table_name, table_comment from information_schema.tables
 where table_schema = database() and table_name = 'learning_report';

select column_name, column_type, column_comment from information_schema.columns
 where table_schema = database() and table_name = 'learning_report'
 order by ordinal_position;
-- 期望：12 列

select column_name, column_type, column_comment from information_schema.columns
 where table_schema = database() and table_name = 'learning_comment' and column_name = 'status';
-- 期望：1 行，char(1)，默认 '0'

select dict_value, dict_label from sys_dict_data
 where dict_type = 'report_reason' order by dict_sort;
-- 期望：9 条

select menu_id, menu_name, parent_id, menu_type, perms from sys_menu
 where perms like 'audit:report:%' order by order_num;
-- 期望：3 条 F，parent_id = 审核菜单

select r.role_key, count(1) as report_perm_count
  from sys_role_menu rm
  join sys_role r on r.role_id = rm.role_id
  join sys_menu m on m.menu_id = rm.menu_id
 where m.perms like 'audit:report:%'
 group by r.role_key;
-- 期望：admin 3 条；common 无记录
