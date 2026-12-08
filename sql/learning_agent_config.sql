-- 系统管理 -> 智能体管理
-- 维护系统实际使用的智能体基础配置；API Key 在后台只展示掩码。

CREATE TABLE IF NOT EXISTS `sys_agent_config` (
  `agent_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '智能体ID',
  `agent_name` varchar(64) NOT NULL COMMENT '智能体名称',
  `agent_code` varchar(64) NOT NULL COMMENT '智能体标识',
  `model_name` varchar(128) NOT NULL COMMENT '模型名称',
  `base_url` varchar(255) NOT NULL COMMENT '模型基础URL',
  `api_key` varchar(512) DEFAULT NULL COMMENT 'API Key，仅后端使用',
  `context_window` int(11) DEFAULT '32768' COMMENT '上下文长度（tokens）',
  `max_tokens` int(11) DEFAULT '1200' COMMENT '单次回复最大tokens',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `is_default` char(1) DEFAULT '0' COMMENT '是否默认（1是 0否）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`agent_id`),
  UNIQUE KEY `uk_agent_code` (`agent_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能体基础配置表';

-- 默认配置：API Key 留空时回退到 agent-service/.env，后台填写后立即优先生效
INSERT INTO `sys_agent_config`
(`agent_name`, `agent_code`, `model_name`, `base_url`, `api_key`, `context_window`, `max_tokens`, `status`, `is_default`, `remark`, `create_by`, `create_time`, `update_time`)
SELECT '默认智能体', 'default', 'deepseek-flash', 'https://api.deepseek.com/v1', '', 32768, 1200, '0', '1', '系统默认对话模型', 'admin', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sys_agent_config` WHERE `agent_code` = 'default');

-- 菜单：系统管理（menu_id=1）下新增“智能体管理”
INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2170, '智能体管理', 1, 10, '/system/agent', 'menuItem', 'C', '0', '1', 'system:agent:view', 'fa fa-cogs', 'admin', NOW(), '维护智能体模型、基础URL、API Key与上下文'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2170);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2171, '智能体新增', 2170, 1, '#', '', 'F', '0', '1', 'system:agent:add', '#', 'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2171);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2172, '智能体修改', 2170, 2, '#', '', 'F', '0', '1', 'system:agent:edit', '#', 'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2172);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `url`, `target`, `menu_type`, `visible`, `is_refresh`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT 2173, '智能体删除', 2170, 3, '#', '', 'F', '0', '1', 'system:agent:remove', '#', 'admin', NOW(), ''
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `menu_id` = 2173);

INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2170 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2171 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2172 FROM `sys_role` WHERE `role_key` = 'admin';
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT `role_id`, 2173 FROM `sys_role` WHERE `role_key` = 'admin';
