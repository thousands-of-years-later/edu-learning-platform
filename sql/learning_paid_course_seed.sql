-- ----------------------------
-- 付费课程演示数据
--
-- 目标库：learning_platform
-- 说明：
--   1. 新增 3 门已审核、已上架的付费课程；
--   2. 每门课程配 2 个章节和 2 个可播放视频；
--   3. 脚本可重复执行，已存在的同名课程/章节/视频不会重复插入；
--   4. 视频地址复用现有课程已上传的 OSS 预览地址，仅用于功能演示。
-- ----------------------------

SET NAMES utf8mb4;
START TRANSACTION;

-- 1. Spring Boot 3 企业级实战
INSERT INTO learning_course
  (course_name, category_id, author_id, price, audit_status, audit_remark, audit_by, audit_time,
   cover_url, intro, status, del_flag, create_by, create_time, update_by, update_time, remark)
SELECT
  'Spring Boot 3 企业级实战', 135, 1, 39.90, 'APPROVED', '演示数据，审核通过', 'admin', NOW(),
  'https://zhinengguanggaopingtai.oss-cn-shanghai.aliyuncs.com/upload/2026/10/27/3_20261027203937A003.jpg',
  '从 REST 接口、参数校验到权限与部署，完成一个可上线的 Spring Boot 3 项目。',
  '0', '0', 'admin', NOW(), '', NOW(), '演示用付费课程'
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course WHERE course_name = 'Spring Boot 3 企业级实战' AND del_flag = '0'
);
SET @c1 = (SELECT course_id FROM learning_course WHERE course_name = 'Spring Boot 3 企业级实战' AND del_flag = '0' ORDER BY course_id DESC LIMIT 1);

INSERT INTO learning_course_chapter
  (course_id, chapter_title, chapter_content, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c1, '第一章 工程搭建与接口开发', '完成 Spring Boot 3 工程初始化，编写第一个 REST 接口并统一响应结构。', 1, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_chapter WHERE course_id = @c1 AND chapter_title = '第一章 工程搭建与接口开发' AND del_flag = '0'
);
SET @ch11 = (SELECT chapter_id FROM learning_course_chapter WHERE course_id = @c1 AND chapter_title = '第一章 工程搭建与接口开发' AND del_flag = '0' ORDER BY chapter_id DESC LIMIT 1);

INSERT INTO learning_course_chapter
  (course_id, chapter_title, chapter_content, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c1, '第二章 权限、异常与部署', '接入登录鉴权、全局异常处理和打包部署，形成可运行的后端服务。', 2, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_chapter WHERE course_id = @c1 AND chapter_title = '第二章 权限、异常与部署' AND del_flag = '0'
);
SET @ch12 = (SELECT chapter_id FROM learning_course_chapter WHERE course_id = @c1 AND chapter_title = '第二章 权限、异常与部署' AND del_flag = '0' ORDER BY chapter_id DESC LIMIT 1);

INSERT INTO learning_course_video
  (course_id, chapter_id, video_title, video_url, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c1, @ch11, '01-Spring Boot 3 工程初始化',
       'http://43.142.9.214/oss-preview/upload/2026/11/24/第1章-入门篇-01-初始Java_20261124111308A001.mp4',
       1, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_video WHERE course_id = @c1 AND video_title = '01-Spring Boot 3 工程初始化' AND del_flag = '0'
);

INSERT INTO learning_course_video
  (course_id, chapter_id, video_title, video_url, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c1, @ch12, '02-接口权限与异常处理',
       'http://43.142.9.214/oss-preview/upload/2026/11/25/_26_ 8分钟搞懂面向对象编程_20261125171100A001.mp4',
       1, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_video WHERE course_id = @c1 AND video_title = '02-接口权限与异常处理' AND del_flag = '0'
);

-- 2. MySQL 索引与慢查询调优
INSERT INTO learning_course
  (course_name, category_id, author_id, price, audit_status, audit_remark, audit_by, audit_time,
   cover_url, intro, status, del_flag, create_by, create_time, update_by, update_time, remark)
SELECT
  'MySQL 索引与慢查询调优', 134, 1, 29.90, 'APPROVED', '演示数据，审核通过', 'admin', NOW(),
  'https://zhinengguanggaopingtai.oss-cn-shanghai.aliyuncs.com/upload/2026/10/27/2_20261027203926A002.jpg',
  '围绕 B+ 树索引、执行计划和慢查询日志，完成一次真实的 SQL 调优。',
  '0', '0', 'admin', NOW(), '', NOW(), '演示用付费课程'
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course WHERE course_name = 'MySQL 索引与慢查询调优' AND del_flag = '0'
);
SET @c2 = (SELECT course_id FROM learning_course WHERE course_name = 'MySQL 索引与慢查询调优' AND del_flag = '0' ORDER BY course_id DESC LIMIT 1);

INSERT INTO learning_course_chapter
  (course_id, chapter_title, chapter_content, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c2, '第一章 索引原理与执行计划', '理解 B+ 树索引、联合索引最左前缀与 EXPLAIN 执行计划。', 1, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_chapter WHERE course_id = @c2 AND chapter_title = '第一章 索引原理与执行计划' AND del_flag = '0'
);
SET @ch21 = (SELECT chapter_id FROM learning_course_chapter WHERE course_id = @c2 AND chapter_title = '第一章 索引原理与执行计划' AND del_flag = '0' ORDER BY chapter_id DESC LIMIT 1);

INSERT INTO learning_course_chapter
  (course_id, chapter_title, chapter_content, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c2, '第二章 慢查询诊断与优化', '通过慢查询日志定位问题 SQL，完成索引与写法优化。', 2, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_chapter WHERE course_id = @c2 AND chapter_title = '第二章 慢查询诊断与优化' AND del_flag = '0'
);
SET @ch22 = (SELECT chapter_id FROM learning_course_chapter WHERE course_id = @c2 AND chapter_title = '第二章 慢查询诊断与优化' AND del_flag = '0' ORDER BY chapter_id DESC LIMIT 1);

INSERT INTO learning_course_video
  (course_id, chapter_id, video_title, video_url, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c2, @ch21, '01-索引原理与 EXPLAIN',
       'http://43.142.9.214/oss-preview/upload/2026/11/25/5分钟讲透索引_20261125171912A002.mp4',
       1, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_video WHERE course_id = @c2 AND video_title = '01-索引原理与 EXPLAIN' AND del_flag = '0'
);

INSERT INTO learning_course_video
  (course_id, chapter_id, video_title, video_url, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c2, @ch22, '02-慢 SQL 实战调优',
       'http://43.142.9.214/oss-preview/upload/2026/11/25/31、SQL优化-不要写selelct星_20261125171935A003.mp4',
       1, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_video WHERE course_id = @c2 AND video_title = '02-慢 SQL 实战调优' AND del_flag = '0'
);

-- 3. Redis 高并发缓存设计
INSERT INTO learning_course
  (course_name, category_id, author_id, price, audit_status, audit_remark, audit_by, audit_time,
   cover_url, intro, status, del_flag, create_by, create_time, update_by, update_time, remark)
SELECT
  'Redis 高并发缓存设计', 134, 1, 49.90, 'APPROVED', '演示数据，审核通过', 'admin', NOW(),
  'https://zhinengguanggaopingtai.oss-cn-shanghai.aliyuncs.com/upload/2026/10/27/1_20261027203507A001.jpg',
  '从缓存穿透、击穿、雪崩到热点 Key，设计可落地的高并发缓存方案。',
  '0', '0', 'admin', NOW(), '', NOW(), '演示用付费课程'
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course WHERE course_name = 'Redis 高并发缓存设计' AND del_flag = '0'
);
SET @c3 = (SELECT course_id FROM learning_course WHERE course_name = 'Redis 高并发缓存设计' AND del_flag = '0' ORDER BY course_id DESC LIMIT 1);

INSERT INTO learning_course_chapter
  (course_id, chapter_title, chapter_content, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c3, '第一章 缓存模型与失效策略', '掌握 Redis 常用数据结构、过期策略与缓存一致性方案。', 1, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_chapter WHERE course_id = @c3 AND chapter_title = '第一章 缓存模型与失效策略' AND del_flag = '0'
);
SET @ch31 = (SELECT chapter_id FROM learning_course_chapter WHERE course_id = @c3 AND chapter_title = '第一章 缓存模型与失效策略' AND del_flag = '0' ORDER BY chapter_id DESC LIMIT 1);

INSERT INTO learning_course_chapter
  (course_id, chapter_title, chapter_content, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c3, '第二章 高并发缓存实战', '解决缓存穿透、击穿、雪崩与热点 Key 问题。', 2, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_chapter WHERE course_id = @c3 AND chapter_title = '第二章 高并发缓存实战' AND del_flag = '0'
);
SET @ch32 = (SELECT chapter_id FROM learning_course_chapter WHERE course_id = @c3 AND chapter_title = '第二章 高并发缓存实战' AND del_flag = '0' ORDER BY chapter_id DESC LIMIT 1);

INSERT INTO learning_course_video
  (course_id, chapter_id, video_title, video_url, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c3, @ch31, '01-Redis 数据类型精讲',
       'http://43.142.9.214/oss-preview/upload/2026/11/25/02_Redis 五大数据类型详解？_20261125172130A004.mp4',
       1, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_video WHERE course_id = @c3 AND video_title = '01-Redis 数据类型精讲' AND del_flag = '0'
);

INSERT INTO learning_course_video
  (course_id, chapter_id, video_title, video_url, order_num, del_flag, create_by, create_time, update_by, update_time)
SELECT @c3, @ch32, '02-缓存三兄弟解决方案',
       'http://43.142.9.214/oss-preview/edu/course/redis-cache.mp4',
       1, '0', 'admin', NOW(), '', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM learning_course_video WHERE course_id = @c3 AND video_title = '02-缓存三兄弟解决方案' AND del_flag = '0'
);

COMMIT;

-- 自检
SELECT course_id, course_name, price, audit_status, status, del_flag
  FROM learning_course
 WHERE course_name IN ('Spring Boot 3 企业级实战', 'MySQL 索引与慢查询调优', 'Redis 高并发缓存设计')
 ORDER BY course_id;

SELECT c.course_id, c.course_name,
       COUNT(DISTINCT ch.chapter_id) AS chapter_count,
       COUNT(DISTINCT v.video_id) AS video_count
  FROM learning_course c
  LEFT JOIN learning_course_chapter ch ON ch.course_id = c.course_id AND ch.del_flag = '0'
  LEFT JOIN learning_course_video v ON v.course_id = c.course_id AND v.del_flag = '0'
 WHERE c.course_name IN ('Spring Boot 3 企业级实战', 'MySQL 索引与慢查询调优', 'Redis 高并发缓存设计')
   AND c.del_flag = '0'
 GROUP BY c.course_id, c.course_name
 ORDER BY c.course_id;
