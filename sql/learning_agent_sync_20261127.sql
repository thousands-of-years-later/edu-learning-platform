-- ============================================================
-- 腾讯云老库补齐脚本（2026-11-27）
-- 对象：learning_platform @ 43.142.9.214 (edu-mysql)
-- 参照：p01 最新库
-- 说明：结构部分（A）为必须项；数据部分（B）按需执行
-- ============================================================

-- ------------------------------------------------------------
-- A. 结构补齐（当前腾讯云缺失）
-- ------------------------------------------------------------

-- A1. 智能体长期记忆表（整表缺失）
CREATE TABLE IF NOT EXISTS `learning_agent_memory` (
  `memory_id` bigint NOT NULL AUTO_INCREMENT COMMENT '记忆ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `content` varchar(500) NOT NULL COMMENT '记忆内容',
  `source` varchar(32) DEFAULT 'manual' COMMENT '来源：manual/app',
  `status` char(1) DEFAULT '0' COMMENT '0 启用 1 停用',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`memory_id`),
  KEY `idx_user_status` (`user_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='智能体长期记忆';

-- A2. 智能体单步执行记录表（整表缺失）
CREATE TABLE IF NOT EXISTS `learning_agent_step` (
  `step_id` bigint NOT NULL AUTO_INCREMENT COMMENT '步骤ID',
  `task_id` bigint NOT NULL COMMENT '任务ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `seq` int NOT NULL COMMENT '步骤序号，从1递增',
  `step_type` varchar(16) NOT NULL COMMENT 'thought/tool/observation/final',
  `tool_name` varchar(64) DEFAULT NULL COMMENT '工具名',
  `args_json` text COMMENT '工具入参',
  `observation_json` mediumtext COMMENT '工具返回',
  `status` varchar(16) DEFAULT NULL COMMENT 'ok/error',
  `error_code` varchar(64) DEFAULT NULL COMMENT '失败码',
  `elapsed_ms` int DEFAULT NULL COMMENT '耗时毫秒',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`step_id`),
  KEY `idx_task_seq` (`task_id`,`seq`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='智能体单步执行记录';

-- A3. 消息表补两列 + 任务索引（腾讯云现为 10 列，缺 task_id / result_json）
ALTER TABLE `learning_agent_message`
  ADD COLUMN `task_id` bigint DEFAULT NULL COMMENT '关联 learning_agent_task（PPT/视频）' AFTER `refs_json`,
  ADD COLUMN `result_json` mediumtext COMMENT '结构化结果快照（SQL 表格等）' AFTER `task_id`,
  ADD KEY `idx_agent_msg_task` (`task_id`);

-- ------------------------------------------------------------
-- B. 业务数据补齐（可选；执行前请确认）
-- ------------------------------------------------------------

-- B1. 腾讯云有一条已删的测试视频占用了 video_id=208（标题 123123，del_flag=2），
--     会与 p01 的正式视频 208 主键冲突，先清理。
DELETE FROM `learning_course_video` WHERE `video_id` = 208 AND `del_flag` = 2;

-- B2. 补章节：课程 204(Kafka)、205(计算机网络)
INSERT INTO `learning_course_chapter`
  (`chapter_id`, `course_id`, `chapter_title`, `chapter_content`, `order_num`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`)
VALUES
  (207, 204, '第一章-Kafka的概念', '', 0, '0', 'admin', '2026-11-25 17:24:49', 'admin', '2026-11-25 17:25:27'),
  (208, 205, '第一章-计算机网络概述', '', 0, '0', 'admin', '2026-11-25 17:27:13', '', NULL);

-- B3. 补视频
INSERT INTO `learning_course_video`
  (`video_id`, `course_id`, `chapter_id`, `video_title`, `video_url`, `order_num`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `duration`)
VALUES
  (207, 204, 207, '什么是Kafka', 'https://zhinengguanggaopingtai.oss-cn-shanghai.aliyuncs.com/upload/2026/11/25/消息队列Kafka是什么？架构是怎么样的？5分钟快速入门_20261125172626A005.mp4', 0, '0', 'admin', '2026-11-25 17:26:29', 'admin', '2026-11-27 10:35:17', 313),
  (208, 205, 208, '计算机网络概述', 'https://zhinengguanggaopingtai.oss-cn-shanghai.aliyuncs.com/upload/2026/11/25/6分钟速通《计算机网络》_20261125172936A006.mp4', 0, '0', 'admin', '2026-11-25 17:29:38', 'admin', '2026-11-27 10:35:18', 384);

-- B4. 回填章节绑定：腾讯云 201/202/204/206 的 chapter_id 为空，导致目录树平级
UPDATE `learning_course_video` SET `chapter_id` = 201 WHERE `video_id` = 201;
UPDATE `learning_course_video` SET `chapter_id` = 202 WHERE `video_id` = 202;
UPDATE `learning_course_video` SET `chapter_id` = 203 WHERE `video_id` = 203;
UPDATE `learning_course_video` SET `chapter_id` = 204 WHERE `video_id` = 204;
UPDATE `learning_course_video` SET `chapter_id` = 205 WHERE `video_id` = 205;
UPDATE `learning_course_video` SET `chapter_id` = 206 WHERE `video_id` = 206;

-- B5. 时长：202/203/204/205/206 当前都是 52 秒，属旧的占位值。
--     不要用 SQL 写死，部署 7150045f 后到后台「课程视频 → 刷新时长」分批探测真实值。
