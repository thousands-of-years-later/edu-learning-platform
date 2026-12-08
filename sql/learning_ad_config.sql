-- ----------------------------
-- 广告配置 A 期：广告位表、配置版本表、初始数据、后台菜单
--
-- 设计：
--   1. learning_ad_slot       广告位（slot_code / placementId / 形态 / 场景 / 策略 JSON）
--   2. learning_ad_config     配置版本（DRAFT / PUBLISHED / ARCHIVED），每次发布生成新版本
--   3. App 匿名接口 GET /api/v1/ad/config 读取 PUBLISHED 版本 + 启用中的广告位
--   4. 领奖接口从 video_feed_reward 的 policy 读取 points / dailyLimit / minWatchSeconds
--
-- 可重复执行。
-- ----------------------------

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `learning_ad_slot` (
  `slot_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '广告位ID',
  `slot_code` varchar(64) NOT NULL COMMENT '广告位编码，客户端按此匹配',
  `slot_name` varchar(64) NOT NULL COMMENT '广告位名称',
  `taku_placement_id` varchar(128) NOT NULL COMMENT 'Taku placementId',
  `slot_type` varchar(16) NOT NULL COMMENT '广告形态：splash/reward/native',
  `scene` varchar(32) NOT NULL COMMENT '场景：startup/video/home/community/task/global',
  `enabled` char(1) DEFAULT '1' COMMENT '是否启用（1启用 0停用）',
  `sort` int(11) DEFAULT '0' COMMENT '排序，越小越靠前',
  `policy_json` text COMMENT '策略JSON，原样下发给客户端',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`slot_id`),
  KEY `idx_ad_slot_code` (`slot_code`),
  KEY `idx_ad_slot_scene` (`scene`, `enabled`, `del_flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告位配置';

CREATE TABLE IF NOT EXISTS `learning_ad_config` (
  `config_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `version` int(11) NOT NULL COMMENT '版本号，自增',
  `status` varchar(16) NOT NULL COMMENT '状态：DRAFT/PUBLISHED/ARCHIVED',
  `schema_version` int(11) DEFAULT '1' COMMENT '协议版本',
  `ttl_seconds` int(11) DEFAULT '300' COMMENT '客户端缓存秒数',
  `global_json` text COMMENT '全局开关与频控JSON',
  `rollout_json` text COMMENT '灰度JSON',
  `publish_by` varchar(64) DEFAULT NULL COMMENT '发布人',
  `publish_time` datetime DEFAULT NULL COMMENT '发布时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`config_id`),
  UNIQUE KEY `uk_ad_config_version` (`version`),
  KEY `idx_ad_config_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告配置版本';

-- 初始广告位：4 个示例位，placementId 为占位值，联调前替换为前端真实值
INSERT INTO `learning_ad_slot`
(`slot_code`, `slot_name`, `taku_placement_id`, `slot_type`, `scene`, `enabled`, `sort`, `policy_json`, `del_flag`, `create_by`, `create_time`, `remark`)
SELECT 'startup_splash', '开屏广告', 'b6afa6816ebca2', 'splash', 'startup', '1', 10,
       '{"waitTimeoutMs":3500,"minShowMs":900,"safetyTimeoutMs":8000,"maxPerDay":2,"firstLaunchOnly":true,"wifiOnly":false}',
       '0', 'admin', NOW(), '启动开屏'
WHERE NOT EXISTS (SELECT 1 FROM `learning_ad_slot` WHERE `slot_code` = 'startup_splash' AND `del_flag` = '0');

INSERT INTO `learning_ad_slot`
(`slot_code`, `slot_name`, `taku_placement_id`, `slot_type`, `scene`, `enabled`, `sort`, `policy_json`, `del_flag`, `create_by`, `create_time`, `remark`)
SELECT 'video_feed_reward', '视频激励广告', 'b6afe4cbc255ec', 'reward', 'video', '1', 20,
       '{"points":10,"dailyLimit":3,"minWatchSeconds":15,"intervalVideos":5,"autoPlay":true,"countdownSeconds":3,"readyTimeoutMs":5000,"allowSkip":true,"maxAutoPerSession":3,"wifiOnlyAutoPlay":false,"showWhenLimitReached":false}',
       '0', 'admin', NOW(), '短视频流每5条自动播放，看完发积分'
WHERE NOT EXISTS (SELECT 1 FROM `learning_ad_slot` WHERE `slot_code` = 'video_feed_reward' AND `del_flag` = '0');

INSERT INTO `learning_ad_slot`
(`slot_code`, `slot_name`, `taku_placement_id`, `slot_type`, `scene`, `enabled`, `sort`, `policy_json`, `del_flag`, `create_by`, `create_time`, `remark`)
SELECT 'home_feed_native', '首页信息流原生广告', 'b6afd163769e9e', 'native', 'home', '1', 30,
       '{"position":1,"heightDp":96}',
       '0', 'admin', NOW(), '首页推荐流第1条'
WHERE NOT EXISTS (SELECT 1 FROM `learning_ad_slot` WHERE `slot_code` = 'home_feed_native' AND `del_flag` = '0');

INSERT INTO `learning_ad_slot`
(`slot_code`, `slot_name`, `taku_placement_id`, `slot_type`, `scene`, `enabled`, `sort`, `policy_json`, `del_flag`, `create_by`, `create_time`, `remark`)
SELECT 'community_feed_native', '社区信息流原生广告', 'b6afd16b15f1db', 'native', 'community', '1', 40,
       '{"position":3,"heightDp":96}',
       '0', 'admin', NOW(), '社区帖子流第3条'
WHERE NOT EXISTS (SELECT 1 FROM `learning_ad_slot` WHERE `slot_code` = 'community_feed_native' AND `del_flag` = '0');

-- 初始版本：v1 已发布，v2 草稿
INSERT INTO `learning_ad_config`
(`version`, `status`, `schema_version`, `ttl_seconds`, `global_json`, `rollout_json`,
 `publish_by`, `publish_time`, `create_by`, `create_time`, `remark`)
SELECT 1, 'PUBLISHED', 1, 300,
       '{"enabled":true,"autoPlayEnabled":true,"frequency":{"minIntervalSeconds":60,"maxPerSession":3,"maxPerDay":10}}',
       '{"minAppVersion":"1.0.0","maxAppVersion":null,"channel":null,"percent":100}',
       'admin', NOW(), 'admin', NOW(), '初始版本'
WHERE NOT EXISTS (SELECT 1 FROM `learning_ad_config`);

INSERT INTO `learning_ad_config`
(`version`, `status`, `schema_version`, `ttl_seconds`, `global_json`, `rollout_json`,
 `create_by`, `create_time`, `remark`)
SELECT 2, 'DRAFT', 1, 300,
       '{"enabled":true,"autoPlayEnabled":true,"frequency":{"minIntervalSeconds":60,"maxPerSession":3,"maxPerDay":10}}',
       '{"minAppVersion":"1.0.0","maxAppVersion":null,"channel":null,"percent":100}',
       'admin', NOW(), '初始草稿'
WHERE NOT EXISTS (SELECT 1 FROM `learning_ad_config` WHERE `version` = 2);

-- 后台菜单：系统管理 -> 广告管理 -> 广告配置 / 广告位管理
INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2180, '广告管理', 1, 9, '#', '', 'M', '0', '1', '', 'fa fa-bullseye', 'admin', NOW(), '广告配置与广告位'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2180);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2181, '广告配置', 2180, 1, '/ad/config', '', 'C', '0', '1', 'ad:config:view', 'fa fa-sliders', 'admin', NOW(), '全局开关、频控、灰度、版本发布'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2181);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2182, '广告位管理', 2180, 2, '/ad/slot', '', 'C', '0', '1', 'ad:slot:view', 'fa fa-th-large', 'admin', NOW(), '广告位与 placementId'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2182);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2187, '广告配置修改', 2181, 1, '#', '', 'F', '0', '1', 'ad:config:edit', '#', 'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2187);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2188, '广告配置发布', 2181, 2, '#', '', 'F', '0', '1', 'ad:config:publish', '#', 'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2188);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2183, '广告位新增', 2182, 1, '#', '', 'F', '0', '1', 'ad:slot:add', '#', 'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2183);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2184, '广告位修改', 2182, 2, '#', '', 'F', '0', '1', 'ad:slot:edit', '#', 'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2184);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2185, '广告位删除', 2182, 3, '#', '', 'F', '0', '1', 'ad:slot:remove', '#', 'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2185);

INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2180 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2181 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2182 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2183 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2184 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2185 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2187 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2188 FROM `sys_role` WHERE `role_key` = 'admin';

SELECT menu_id, menu_name, parent_id, order_num, url, perms
  FROM `sys_menu` WHERE menu_id IN (2180, 2181, 2182, 2183, 2184, 2185, 2187, 2188)
 ORDER BY parent_id, order_num, menu_id;
