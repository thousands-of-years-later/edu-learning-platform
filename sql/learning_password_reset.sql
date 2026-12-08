-- ----------------------------
-- 忘记密码验证码表 learning_password_reset_code
--
-- 用途：
--   小程序 / H5 / App 未登录时申请验证码、重置密码。
--   只存验证码摘要（SHA-256），不存明文；验证码一次性使用。
--
-- 关键字段：
--   phone       手机号（登录账号）
--   code_hash   手机号 + 验证码 + 服务端密钥 的 SHA-256
--   expire_time 过期时间（默认 10 分钟）
--   used        是否已使用（0未使用 1已使用）
--   attempts    已输错次数（默认最多 5 次）
--   request_ip  申请 IP，排查刷接口用
--
-- 本脚本可重复执行（幂等）。
--
-- 执行方式：
--   mysql --default-character-set=utf8mb4 -h<HOST> -P3306 -u<USER> -p learning_platform < sql/learning_password_reset.sql
--
-- 注意：本表由 Mapper 直接读写，不进 EhCache，执行完【不需要重启应用】。
-- ----------------------------

SET NAMES utf8mb4;

create table if not exists learning_password_reset_code (
  id           bigint       not null auto_increment comment '主键',
  phone        varchar(11)  not null                comment '手机号（登录账号）',
  code_hash    varchar(64)  not null                comment '验证码 SHA-256 摘要',
  expire_time  datetime     not null                comment '过期时间',
  used         tinyint(1)   not null default 0      comment '是否已使用（0未使用 1已使用）',
  attempts     int          not null default 0      comment '已输错次数',
  request_ip   varchar(128) default ''              comment '申请 IP',
  create_time  datetime     not null                comment '创建时间',
  primary key (id),
  key idx_prc_phone_time (phone, create_time),
  key idx_prc_expire (expire_time)
) engine=innodb auto_increment=1 comment = '忘记密码验证码表';

-- ----------------------------
-- 自检
-- ----------------------------
select table_name, table_comment from information_schema.tables
 where table_schema = database() and table_name = 'learning_password_reset_code';
-- 期望：1 张表

select count(*) as current_rows from learning_password_reset_code;
-- 期望：0
