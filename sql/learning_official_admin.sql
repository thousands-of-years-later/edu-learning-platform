-- ----------------------------
-- 官方管理员账号：让 admin 成为可展示、可关注的用户
--
-- 背景：
--   admin 已经是 sys_user 里的真实用户（user_id=1），但显示名是「管理员」，
--   且 learning_user_profile 没有对应资料行。前台查看/关注时只有 ID 和角色感，
--   没有「官方管理员」这个可识别的用户身份。
--
-- 本脚本只做两件事：
--   1) 把 admin 的显示名改成「官方管理员」（sys_user.user_name，不是登录名）；
--   2) 补一条 learning_user_profile 资料行，让公开主页有简介可展示。
--
-- 没有改 user_type：
--   admin 仍是系统管理员（user_type='00'）。关注链路
--   FollowMapper.existsUser 只校验 status='0' 且 del_flag='0'，
--   不校验 user_type；公开主页也只查 sys_user + learning_user_profile。
--   因此不需要把 admin 降级成注册用户，也不会影响后台管理员权限。
--
-- 可重复执行（幂等）。
--
-- 执行完需要【退出重新登录】：
--   后台顶栏的 user 对象来自 Shiro Session，登录时已经缓存；
--   不重新登录会继续显示旧名字。
--
-- 执行方式：
--   mysql --default-character-set=utf8mb4 -h43.142.9.214 -P3306 -uedu_dev_03 -p learning_platform < sql/learning_official_admin.sql
-- ----------------------------

SET NAMES utf8mb4;

-- ----------------------------
-- 1、admin 显示名改为「官方管理员」
--    只动 user_name，不动 login_name / 密码 / 角色 / user_type。
-- ----------------------------
update sys_user
   set user_name = '官方管理员',
       update_time = now()
 where user_id = 1
   and login_name = 'admin';

-- ----------------------------
-- 2、补公开主页资料（一用户一行）
--    已存在则只更新简介，重复执行不会插出第二行。
-- ----------------------------
insert into learning_user_profile (user_id, bio, create_time, update_time)
select 1, '学习平台官方账号', now(), now()
  from dual
 where exists (select 1 from sys_user where user_id = 1 and login_name = 'admin')
   and not exists (select 1 from learning_user_profile where user_id = 1);

update learning_user_profile
   set bio = '学习平台官方账号',
       update_time = now()
 where user_id = 1;

-- ----------------------------
-- 3、自检
-- ----------------------------
select user_id, login_name, user_name, user_type, status, del_flag
  from sys_user
 where user_id = 1;

select user_id, bio, create_time, update_time
  from learning_user_profile
 where user_id = 1;

-- 期望：user_name=官方管理员；profile 恰好 1 行
