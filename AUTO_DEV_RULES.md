# 智能广告基座学习平台 — 全项目自动开发总控协议 · 规则文件

> 本文件为自动开发总控协议的核心规则文件。
> 每次自动开发阶段启动时必须先读取本文件。
> 违反本文件中任何硬规则将导致自动开发立即停止。

---

## 〇、当前项目基线（2026-12-09）

自动开发开始前，先用本节校准事实，禁止沿用旧交接文档里的过期架构：

| 项 | 当前事实 |
|---|---|
| 代码仓库 | `edu-learning-platform/`，日常分支 `category`，发布基线 `deploy` |
| 后端 | Java 17 + Spring Boot 4.1.0 + RuoYi 4.8.3 + Shiro + MyBatis |
| 管理端 | RuoYi Thymeleaf 模板，不是独立 Vue 工程 |
| C 端 API | `/api/v1/**`，Token 鉴权 |
| 智能体 | 独立 `agent-service`（Python/FastAPI），由 Java 通过内网 `8100` 调用 |
| 数据库 | MySQL 8.0，库 `learning_platform`，`utf8mb4` |
| 缓存/文件 | 文件走阿里云 OSS（Bucket zhinengguanggaopingtai），MinIO 作本地对象存储；当前栈未启用 Redis |
| 实验室部署服 | `http://192.168.100.3`，部署目录 `/home/hk/jenkins/learning-platform`，容器 `lab-p161-*` |
| 实验室端口分配 | 后端 `1000`、智能体 `1001`、MySQL `1002`、MinIO `1003`(API)/`1004`(控制台)；`1020` 起属 p02，`1060` p04，`1080` p05，不要占用 |
| 腾讯云生产 | `http://43.142.9.214:8080`，`/www/wwwroot/edu-smart-learning`，容器 `edu-*` |
| 部署方式 | Docker Compose 单机编排（项目名 `lab-p161`）：`mysql` + `minio` + `backend` + `agent`；无 Redis 容器 |
| CI/CD | 代码 GitLab `http://192.168.100.247:5000/lab-leaders/u112.git`（`main` 为发布基线）；Jenkins `http://192.168.100.247:4000/job/leader-u112/` 每 5 分钟轮询，调用 `.3:7180` 部署钩子完成打包替换与重启 |
| 代码检出 | 服务器 `/home/hk/jenkins/repo`；部署脚本 `~/jenkins/deploy-from-git.sh`；日志 `~/jenkins/deploy.log`、`~/jenkins/hook.log` |
| 交付文档 | 项目主目录 `智能广告基座（学习平台）项目部署文档.docx`；部署变量在 `docker-compose.yml` 的 `environment` 段 |
| 当前功能状态 | 课程购物车/订单、课程下架/批量下架、课程删除申请审核、广告配置 A 期、忘记密码后端、帖子/评论举报与后台举报审核已实现 |
| 当前短板 | 忘记密码未接真实短信，默认 `PASSWORD_RESET_SMS_PROVIDER=log`；生产必须接短信并关闭 `PASSWORD_RESET_DEV_RETURN_CODE` |
| 当前后台状态 | p01 已清理若依品牌与菜单；腾讯云已于 2026-12-01 同步（HEAD `42154688`），2026-12-09 的课程交易/广告/忘记密码改动尚未发布 |

**事实优先级**：实际代码 > 本文件 > README > `CLAUDE_PROJECT_HANDOFF.md`。发现文档与代码不一致，先记录并以实际环境为准，再同步文档。

---

## 一、自动开发原则

以下规则为自动开发硬约束，任何阶段不得违反：

1. **每次只做一个阶段** — 不允许跨阶段开发或并行多个阶段
2. **每个阶段必须有开发、审核、质量门、修复、复验** — 五个环节缺一不可
3. **有 P0/P1 必须先修复** — 不允许带着已知问题进入下一阶段
4. **禁止跳过质量门** — 每个阶段完成后必须执行质量门检查
5. **禁止一次性改全项目** — 每个阶段修改文件数不超过 15 个（除全量回归阶段）
6. **禁止无计划新增功能** — 所有功能必须先出现在任务队列（AUTO_DEV_QUEUE.md）中
7. **禁止改既有接口契约** — 已发布到接口设计文档的 URL、请求/响应字段不可随意修改；确需变更必须先更新文档并经小组确认
8. **禁止改既有表结构** — 已定稿的业务表结构以 `完整数据库设计_全模块_v3.md` 和 `sql/` 迁移脚本为准，不可随意增删字段；确需变更须先改设计/迁移脚本，再改代码，并执行、复核
9. **禁止破坏分支约定** — `category` 为日常开发分支，`deploy` 为发布基线；禁止直接改 `master` 历史分支（详见根 README）
10. **禁止接入未经确认的外部服务** — 包括但不限于短信、支付、地图、第三方登录
11. **禁止写死真实密钥** — JWT Secret、数据库密码等必须通过环境变量或配置文件注入，不提交生产密钥
12. **禁止提交敏感凭据** — 密钥、Token、数据库密码、OSS/模型密钥、真实用户数据不得入库；服务器地址/端口可写在内部交接文档，但不得附私钥、密码或可直接利用的凭据

---

## 二、每阶段固定流程

每个自动开发阶段必须严格按以下流程执行：

```
Step  1: 读取 AUTO_DEV_STATE.md（如存在）
Step  2: 读取任务队列 AUTO_DEV_QUEUE.md（如存在）
Step  3: 读取本文件 AUTO_DEV_RULES.md
Step  4: 读取 PROJECT_PROGRESS.md（如存在）
Step  5: 确认当前阶段目标
Step  6: 执行当前阶段开发
Step  7: 自查审核（对照设计文档与编码规范）
Step  8: 执行质量门检查
Step  9: 如果 P0/P1 > 0，执行最小修复（只修问题，不做额外改动）
Step 10: 再次自查与质量门
Step 11: 通过后更新 AUTO_DEV_STATE.md（如存在）
Step 12: 更新 PROJECT_PROGRESS.md
Step 13: git status
Step 14: git add <具体修改文件>
Step 15: git commit -m "<type>(scope): 中文说明"
Step 16: 默认只 commit，不自动 push；用户明确要求或确认后再 push
Step 17: 标记当前阶段完成，进入下一阶段
```

### 修复循环上限

- 如果 Step 8-10 循环超过 2 轮仍未清零 P0/P1，立即停止并等待用户介入
- 不允许无限修复循环

### 工作记录铁律（CRITICAL）

每个阶段结束后必须更新以下文件（如已建立）：

1. **PROJECT_PROGRESS.md** — 项目进度记录，按固定格式追加
2. **AUTO_DEV_QUEUE.md** — 任务队列状态（如存在）
3. **AUTO_DEV_STATE.md** — 当前阶段状态追踪（如存在）

未完成工作记录，**不允许进入下一阶段**。

---

## 三、自动继续条件

只有**全部**满足以下条件时，才能自动进入下一阶段：

- [ ] P0 = 0
- [ ] P1 = 0
- [ ] backend：`mvn clean compile` + `mvn test` 通过，`ruoyi-admin.jar` 可启动
- [ ] 接口冒烟：核心接口返回预期（C端 code=0 / 管理端 code=200）
- [ ] agent-service：Python 语法检查/单测通过，`/internal/health` 正常（如涉及）
- [ ] 管理端模板：Thymeleaf 页面能正常渲染，无 500/白屏（如涉及）
- [ ] 小程序/客户端：构建通过（如涉及）
- [ ] 部署验收：实际运行的 jar/镜像时间与本次构建一致，页面/接口真实生效
- [ ] 未误改接口契约（与接口设计文档对比一致）
- [ ] 未误改表结构（与数据库设计/迁移脚本对比一致）
- [ ] 无敏感信息泄露（密钥/Token/密码未出现在代码中）
- [ ] 文档同步：涉及接口/表结构/需求的改动已同步设计文档
- [ ] git status 正常（无意外修改）

---

## 四、必须停止条件

遇到以下**任一**情况，自动开发必须立即停止，等待用户确认：

### 技术阻塞

- P0 无法自动修复（经过 2 轮修复循环仍未解决）
- P1 连续 2 轮修复仍存在
- 编译错误无法定位（错误信息不明确，超过 30 分钟未解决）
- git 冲突（merge conflict 或 rebase conflict）

### 需要用户决策

- 需要确认接口契约变更（改 URL、改请求/响应字段）
- 需要确认数据库表结构变更（增删字段、改类型）
- 需要确认 UI 大方向（整体风格变更、页面重设计）
- 需要修改项目技术栈（框架升级、新依赖引入、JDK/Node 版本变更）
- 需要新增业务范围（设计文档之外的模块或功能）

### 需要外部资源

- 需要真实接口密钥（短信、支付、第三方登录等）
- 需要真实数据库连接信息（生产库 URL、账号、密码）
- 需要部署服务器账号（测试环境、生产环境）
- 需要安卓签名证书、应用市场账号

### 危险操作

- 需要删除大量文件（5 个以上文件）
- 需要重置数据库 / DROP 表
- 需要 force push 或修改 git 历史

---

## 五、文件修改权限

### 允许修改范围（按模块）

| 模块 | 允许修改 |
|------|---------|
| 若依框架 | `ruoyi-admin/src/**`（含 `resources/templates/**`）、`ruoyi-framework/src/**`、`ruoyi-system/src/**`、`ruoyi-common/src/**`（仅框架级扩展，不改动若依原生逻辑） |
| 业务模块 | `learning-user/src/**`、`learning-course/src/**`、`learning-community/src/**`、`learning-interation/src/**`、`learning-video/src/**`、`learning-api/src/**`、`shopping/src/**` |
| 智能体 | `agent-service/app/**`、`agent-service/requirements*.txt`、`docs/智能体接口契约.md` |
| 部署 | `deploy/**`、项目根 `Dockerfile`、各模块 `pom.xml`（新增依赖） |
| docs | `docs/**` 及项目内所有 md 文档（按文档计划维护） |
| 交付文档 | 项目主目录下的验收交付 Word/PDF（按模板更新，如项目部署文档），不得改模板原件 |
| 根目录 | `README.md`（仅限小组确认的结构性更新）、`AUTO_DEV_RULES.md`、`CLAUDE_PROJECT_HANDOFF.md`、`sql/**` |

### 始终禁止修改（除非用户明确要求）

- 主目录下的 3 份设计文档原件（`.docx`）——它们是文档权威来源，只读
- `FINAL_DELIVERY_CHECKLIST.md` / `FINAL_ACCEPTANCE_CHECKLIST.md`（交付验收由人工审核）
- 已提交且未评审的他人 feature 分支

---

## 六、Git 提交规范

### 分支约定（与根 README 一致）

- `category`：日常开发分支，功能改动默认提交到这里
- `main`：实验室发布基线，GitLab + Jenkins 自动构建以它为准；直接推 `main` 会自动触发部署
- `deploy`：腾讯云历史发布基线，保留不动
- `master`：历史分支，不再直接提交
- `feature/*`：需要隔离的大改动可从 `category` 拉出，完成后合并回 `category`

### 提交信息格式

```
<type>(<scope>): 中文说明
```

允许的类型：`feat` / `fix` / `refactor` / `docs` / `test` / `style` / `chore` / `perf`

示例：

```
feat(backend): 实现内容分类接口
fix(android): 修复登录页验证码倒计时不刷新
docs: 补充接口设计文档错误码说明
test(backend): 新增评论模块单元测试
```

### 提交前检查

1. `git status` 确认修改范围
2. 只 `git add` 明确修改的文件（禁止 `git add -A` 或 `git add .`）
3. 不提交 node_modules、target/、.env、密钥文件、本地配置文件
4. 日常改动提交到 `category`；需要隔离的大改动走 `feature/*` → `category`，发布时再同步 `deploy`

### 推送规则

默认只做本地提交，不自动 push。用户明确要求推送、或确认可以推送后，按顺序执行：

1. `git status` — 确认改动范围
2. `git add` — 暂存明确改动的文件
3. `git commit -m "<type>(scope): 中文说明"` — 提交
4. `git push origin category` — 推送到当前开发分支
5. 用中文输出推送结果和远程提交号

禁止：

- 未经确认自动 push
- `git add -A` / `git add .`
- force push 或改写已推送历史

---

## 七、质量门标准

每个阶段的质量门检查必须覆盖：

| 检查项 | 标准 | 严重级别 |
|--------|------|---------|
| backend 编译错误 | 0 | P0 |
| backend 单元测试失败 | 0 | P0 |
| agent-service 启动/健康检查失败 | 0 | P0 |
| 接口返回与设计文档不符 | 0（核心接口） | P0 |
| 页面白屏 / 运行时崩溃 / 模板 500 | 0 | P0 |
| 接口契约误改 | 0 | P0 |
| 表结构误改 | 0 | P0 |
| 敏感凭据泄露 | 0 | P0 |
| 部署后仍是旧 jar/旧镜像 | 0 | P0 |
| 服务器 `.env` 缺必需键 | 0 | P0 |
| SQL 已改但未执行/未复核 | 0 | P0 |
| 管理端模板渲染错误 | 0 | P1 |
| 数据库 SQL 语法错误（init.sql） | 0 | P1 |
| 文档与代码不一致（口径漂移） | 0 | P1 |
| 未处理的 TODO / 硬编码占位 | 建议清理 | P2 |

---

## 八、知识库与上下文

自动开发阶段启动时，必须加载以下上下文：

1. `README.md` — 项目结构、分支协作流程、本地/服务器启动
2. `CLAUDE_PROJECT_HANDOFF.md` — 项目交接信息（技术栈、配置、环境、已知问题、接手步骤）
3. 数据库设计/接口设计/用例设计（优先读 md 版本）— 表结构、接口、用例
4. `docs/智能体接口契约.md`、`docs/agent-act-openapi.yaml` — 智能体契约
5. `PROJECT_PROGRESS.md`（如存在） — 历史进度、已知问题
6. `AUTO_DEV_QUEUE.md` / `AUTO_DEV_STATE.md`（如存在） — 当前任务与状态
7. `智能广告基座（学习平台）项目部署文档.docx` — 服务器、容器、初始化、权限、备份与故障处理

---

## 九、中文提交与文档规则

### 语言要求

1. 所有阶段报告、开发记录、进度更新必须使用中文。
2. 所有 Git 提交说明必须使用中文（描述部分）。
3. 所有给用户看的说明必须使用中文。

### 完整开发流程

每一轮必须遵守完整流程：

```
查看总体代码 → 查看相关文档 → 设计本轮方案 → 写代码 → 自查审核 → 测试验证 → 修复问题 → 更新记录 → 中文 commit → 用户确认后 push → 进入下一轮
```

禁止：

- 不看项目直接写代码
- 不写计划直接改代码
- 不测试就提交
- 不记录就进入下一阶段
- 不 commit 就进入下一阶段
- 未确认就自动 push，或没验证就说完成

---

## 十、历史故障复盘与硬性防错规则

> 本节由 p01 部署验收、智能体 act 反馈、腾讯云部署、后台 UI 清理等实际故障整理而来。
> 每条按“现象 → 根因 → 固定做法”执行；同类问题第二次出现，视为流程违规。

### 10.1 部署与环境

1. **服务器 `.env` 缺键，后端反复重启**
   - 现象：`Access denied for user 'root'@'...' (using password: NO)`，容器不断重启。
   - 根因：`.env` 只有镜像/端口，缺 `MYSQL_*`、`OSS_*`、`AGENT_*`、模型密钥等 20 个键。
   - 固定做法：`docker compose up` 前先核对 `.env` 必需键；改动前备份 `.env`；缺键补齐后再重建。

2. **`docker compose build backend` 后仍是旧包**
   - 现象：构建命令成功，容器里 jar 时间没变。
   - 根因：compose 里 backend 只有 `image:` 没有 `build:`，该命令是空操作。
   - 固定做法：显式 `docker build -t p01-backend:latest /mnt/A/p01/build`，再 `up -d`；用 `docker inspect` 看镜像创建时间、进容器看 jar 时间。

3. **MySQL 初始化脚本只在空数据卷执行**
   - 现象：改了 `initdb/*.sql`，重启 MySQL 没生效。
   - 根因：数据卷已存在，entrypoint 不会重复执行 initdb。
   - 固定做法：已有库手工执行 SQL；执行后查 `information_schema`/`DESC`/业务查询复核；不要靠重启。

4. **本地启动连到生产库**
   - 现象：本地调试的增删改出现在腾讯云生产数据里。
   - 根因：`application-druid.yml` 默认 `LEARNING_DB_HOST=43.142.9.214`。
   - 固定做法：本地启动前显式设 `LEARNING_DB_HOST=127.0.0.1`；不确定时先打印数据源地址再操作。

5. **p01 整机不可达**
   - 现象：`ping`、ARP、SSH 全不通，页面打不开。
   - 根因：不是应用问题，是机器/网络离线。
   - 固定做法：先确认机器在线，再查 Docker/应用；不要把“机器离线”误判成后端崩溃。

6. **端口/容器映射错误**
   - 固定事实：实验室 `lab-p161-backend-1` 为 `1000 -> 80`（智能体 1001、MySQL 1002、MinIO 1003/1004）；腾讯云为 `8080 -> 80`，容器名 `edu-*`；旧 `p01-backend` 已停用，仅保留数据卷作回滚。
   - 固定做法：先 `docker ps` 看映射和状态，再访问对应端口；不要凭记忆猜端口。

7. **PowerShell 不支持 `<` 重定向**
   - 现象：远端执行 `mysql ... < file.sql` 失败或语法错误。
   - 固定做法：先 `scp` 上传 SQL，再 `ssh "... docker exec -i <容器> mysql ... < /tmp/file.sql"`；SSH/SCP/Maven/Git 一律用全路径。

8. **MySQL 中文乱码**
   - 固定做法：命令行查询统一加 `--default-character-set=utf8mb4`；导入 SQL 前确认文件编码为 UTF-8。

9. **只改文档却期待页面变化**
   - 现象：推了 md 后自动部署没有重建镜像。
   - 根因：`auto-deploy.sh` 对 `docs/`、`*.md` 会跳过构建。
   - 固定做法：改代码/模板/配置必须走完整部署；只改文档时不要期待 UI 变化。

10. **构建成功不等于部署成功**
    - 现象：本地 `BUILD SUCCESS`，线上仍是旧界面/旧接口。
    - 固定做法：部署后核对容器启动时间、镜像标签、容器内 jar 时间、页面标题/接口响应；四项至少核对两项。

### 10.2 若依后台

1. **菜单由数据库驱动**
   - `sys_menu` 控制侧栏；隐藏用 `visible='1'`，显示用 `'0'`。
   - `sys_menu` 没有 `status` 字段，不要写不存在的列。
   - 删除菜单会导致角色授权、历史链接一起丢失；优先隐藏，保留回滚能力。

2. **“实例演示”不是数据库菜单**
   - 它写在 `index.html` / `index-topnav.html` 的静态块里，由 `ruoyi.demoEnabled` 控制。
   - 隐藏数据库菜单的 SQL 对它无效；正确做法是 `demoEnabled: false`，重建后端。

3. **品牌清理要覆盖模板**
   - 登录页 `login.html`、框架 `index.html` / `index-topnav.html`、首页 `main.html`、注册页、错误页、评论页动态标题都要查。
   - 管理员显示名来自 `sys_user.user_name`，不是模板写死；改数据库后要重新登录/刷新。

4. **旧 jar 会让改动“看不见”**
   - 现象：模板已改，页面还是旧文案。
   - 固定做法：重新 `package`，确认 `ruoyi-admin/target/ruoyi-admin.jar` 时间，上传后显式重建镜像。

5. **不要删除演示代码就当清理完成**
   - 当前只关闭入口，`/demo/**` Controller 和模板仍在；确认不再需要后再单独清理，避免误删依赖。

### 10.3 Java / MyBatis / 框架

1. **Mapper 简单类名冲突**
   - 现象：启动报 `ConflictingBeanDefinitionException: 'sensitiveWordMapper'`，容器重启循环。
   - 根因：不同模块存在同名 Mapper，MyBatis 按简单类名注册 Bean。
   - 固定做法：Mapper 加模块前缀（如 `CommentSensitiveWordMapper`），不要跨模块复用同名类。

2. **Spring Boot 4 不自动提供 ObjectMapper Bean**
   - 现象：`@Autowired ObjectMapper` 启动失败。
   - 固定做法：按项目惯例 `new ObjectMapper()`，或显式声明 Bean；不要假设 Boot 4 与旧版一致。

3. **Java HttpClient 默认 HTTP/2**
   - 现象：调 Python 服务返回 400，日志 `Unsupported upgrade request`。
   - 根因：uvicorn 不支持 h2c。
   - 固定做法：`HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)`。

4. **lambda 捕获被重新赋值的变量**
   - 现象：编译报 “local variables referenced from a lambda expression must be final or effectively final”。
   - 固定做法：进 lambda 前复制到 `final` 变量（如 `final String goalText = goal;`）。

5. **接口前缀变更会打断老客户端**
   - 现象：`/agent/**` 请求 302 到登录页，客户端以为接口消失。
   - 根因：Controller 映射改到 `/api/v1/agent`，Shiro `/**` 拦截。
   - 固定做法：新旧前缀同时映射；`ShiroConfig` 放行 `/agent/**`；`ApiTokenFilter` 同时挂 `/agent/*`；不要放开匿名。

6. **`outputJson` 是 JSON 字符串**
   - 前端/调用方必须二次 `JSON.parse`；后端不要把它序列化成对象又当字符串返回。
   - 失败时 `outputJson` 可能为空，错误原因看同级 `errorMsg`/`errorCode`。

7. **任务进度字段口径要写清**
   - `progress` 不是连续百分比，可能是 0/5/100 或按步递增；
   - `maxSteps` 是模型推理轮次，`stepCount` 是落库事件行数，`toolCallCount` 是工具调用次数；
   - 超限时 `outputJson` 要带 `rounds/maxSteps/toolCallCount/truncated/degraded/degradeReason`。

8. **不要把原始异常直接给用户**
   - 现象：页面出现 ASR 原始 JSON、`request_id`、堆栈。
   - 固定做法：统一 `friendlyError()`/`_clean_reason()`，只给中文短句，详细错误进日志/`errorCode`。

### 10.4 智能体 / RAG

1. **身份/能力/寒暄不能走课程检索**
   - 现象：“你是谁”“你能干什么”返回“课程资料中没有找到”。
   - 固定做法：入口先做意图分层（安全 → 元问题 → 域内 → 域外）；元问题固定话术、`retrieved=0`、不调模型；域外拒答并引导；域内空检索给三段式澄清，不说单句“没有找到”。

2. **`intent` 要能还原**
   - 当前只随响应/`outputJson` 返回，没有落到消息表；历史会话前端无法还原标签。
   - 固定做法：给 `learning_agent_message` 加 `intent` 字段，落库并在历史接口返回；前端按 `intent` 映射标签，不要继续写死“课程问答”。

3. **学习统计必须区分平台口径和个人口径**
   - 现象：问“平台有多少门课”和“我学了多少”互相串数据。
   - 固定做法：工具入参/提示词明确 `scope=platform|user`；个人统计强制带 `user_id`；返回里写清统计口径；补两类问题回归用例。

4. **记忆候选只记用户自述事实**
   - 不记平台事实、课程内容、系统配置、助手行为。
   - 最多 3 条；同一事实去重；过滤“希望助手记住/请助手/以上信息”等元信息；正文残留 `<<MEMORY` 要截断。
   - 写入仍走用户确认，不自动落库；`act` 禁止说“已记住/已保存”。

5. **refs 不能硬凑 top-k**
   - 现象：问“计算机网络”返回 uni-app、Kafka、Java Stream。
   - 固定做法：分数阈值 + 与最高分相对差 + 关键词覆盖（标题/分类/摘要）三重过滤；没有相关内容返回 `refs=[]`、`matched=false`；阈值换 embedding 模型后重新标定。

6. **视频地址必须公网可访问**
   - 现象：ASR `FILE_DOWNLOAD_FAILED`。
   - 根因：`video_url` 是 `/profile/upload/...` 站内相对路径。
   - 固定做法：转存 OSS，写 `https://` 完整 URL；非 http(s) 前置校验并友好降级；ASR 错误码映射成中文文案。

7. **评论违禁词不能漏**
   - 帖子有校验、评论没有，是实际漏洞。
   - 固定做法：评论写入前调用统一 checker；跨模块依赖成环时用只读 Mapper，不要反向依赖 community；归一化后子串匹配；查库失败按空词库放行并记 warn。

8. **取消/幂等/重试的边界要写清**
   - 取消标记当前在 JVM 内存，单实例有效；多实例要换 Redis 或让 Python 轮询任务状态。
   - 超时不重试（避免等待翻倍）；有副作用工具不重试；非超时 `TOOL_ERROR` 最多重试 1 次。
   - 幂等键：显式 key 永久幂等；不传时用 `userId+goal+时间桶`；唯一索引兜底。

### 10.5 数据与检索

1. 测试数据必须清理：测试会话/任务/记忆/评论用软删或删除，清理后复查计数，不能污染真实用户数据。
2. 表结构变更先改设计/迁移脚本，再改代码；执行后必须查询复核，不能只看脚本“执行成功”。
3. 智能体只读账号只授 `v_agent_*` 视图，不要为了查数方便放开业务表。
4. 课程数据可能不全（如 Kafka、计算机网络无章节/视频），回答“没有内容”前先查数据，不要误判为检索 bug。
5. 相对路径视频、失效 OSS 链接、签名过期都会让 ASR/下载失败；统一用公共读直链或重新签名接口。
6. SQL 结果只存前 20 行是已知边界，长结果不要承诺完整回看。

### 10.6 客户端契约

1. `outputJson`、`argsJson`、`observationJson` 都是字符串，客户端要二次解析。
2. `progress` 不是连续百分比；不要用固定 0/100 判断卡死。
3. `refs` 是结构化来源（课程/帖子），正文不要重复写“来源：…”。
4. 记忆候选必须用户确认后才写入；前端不要自动提交。
5. 历史结果卡依赖任务表；任务被清理后按“结果已失效”降级，不要白屏。
6. 接口前缀、字段、枚举变更必须同步 `docs/智能体接口契约.md` 和 OpenAPI，再通知客户端。

### 10.7 交付与流程

1. 禁止 `git add -A` / `git add .`；只暂存明确修改的文件。
2. 默认只 commit，不自动 push；push 前由用户确认。
3. 每次改动后更新 `AUTO_DEV_RULES.md`、`CLAUDE_PROJECT_HANDOFF.md`、README 中受影响的部分。
4. p01 验证通过不等于腾讯云生效；两边都要核对版本和页面。
5. 测试记录按 14 列 Markdown 表格输出（功能模块/用例名称/测试步骤/预期结果/前置条件/测试人员/实际结果/测试结果/缺陷描述/严重程度/优先级/缺陷状态/解决方案/测试附件）。
6. 没有真实部署/接口/页面验证，不得说“已完成”。
7. `deploy/docker-compose.yml` 的端口、容器名、服务名、环境变量发生变化时，必须同步 `deploy/.env.example`、`deploy/README-deploy.md`、根 README 和项目部署文档。
8. 新增后端环境变量必须同时写入 `deploy/.env.example` 和 compose 的 `backend.environment`；只写 `application.yml` 会导致容器内读不到。
9. 项目部署文档必须按模板七章编写，至少覆盖：服务器配置、客户端配置、网络结构、软件清单、安装步骤、数据库初始化、权限管理、常见故障、备份与回滚。
10. 部署文档不得写入真实密码、AK/SK、Token、私钥；示例统一用 `CHANGE_ME` 或 `<按实际填写>`。
11. 部署文档中的命令必须能在真实服务器执行；PowerShell 不支持的 `<` 重定向不要写进 Linux 部署步骤，Windows 本地步骤单独标注。
12. 交付前核对：部署文档中的容器名、端口、`.env` 键、SQL 文件名与仓库当前版本一致；不一致先改文档再交付。

### 10.8 已知问题与待办状态

| # | 问题 | 现状 | 优先级 | 下一步 |
|---|---|---|---|---|
| 1 | `query_learning_stats` 平台/个人口径混用 | 未修 | P1 | 加 `scope`，个人统计强制 `user_id`，补回归 |
| 2 | `intent` 未落消息表 | 未修 | P1 | 加字段、落库、历史接口返回 |
| 3 | 记忆候选可能写入平台事实 | 未修 | P1 | 候选过滤 + 回归用例 |
| 4 | 腾讯云后台同步 | 已完成（2026-12-01，HEAD `42154688`） | — | 无需处理 |
| 5 | 登录背景图/favicon 仍是若依资源 | 未换 | P2 | 替换静态资源 |
| 6 | `/demo/**` 代码未删除 | 仅关入口 | P2 | 确认后清理 Controller/模板 |
| 7 | 课程 204/205 缺章节视频；部分视频仍是相对路径 | 部分 | P1 | 补数据、转 OSS |
| 8 | 评论违禁词只覆盖评论正文 | 部分 | P2 | 其他入口逐步接入 |
| 9 | refs 阈值依赖当前 embedding 模型 | 已知 | P2 | 换模型后重标 |
| 10 | act 取消仅单实例有效 | 已知 | P2 | 换 Redis/轮询 |
| 11 | 历史结果卡依赖任务表，SQL 只存 20 行 | 已知 | P2 | 前端降级/按需扩存储 |
| 12 | p01/腾讯云 `.env` 键不齐会启动失败 | 已踩坑 | P0 | 重建前核对键 |
| 13 | 忘记密码未接真实短信 | 未接 | P1 | 生产前实现 `PasswordResetCodeSender` 短信通道，关闭 devCode |
| 14 | 项目部署文档中的服务器 CPU/内存/硬盘为建议值 | 待核对 | P2 | 交付前按实际云主机规格替换 |
| 15 | `deploy/.env.example` 与 compose 环境变量需同步 | 已补/持续核对 | P1 | 新增变量时同时改两处并复核 |

### 10.9 新故障入库模板

每次遇到新问题，修复后按下面格式追加到本节，不能只修不记：

```text
现象：
影响范围：
根因：
修复：
回归验证：
新增/修改的规则：
```

---

## 版本历史

| 日期 | 版本 | 说明 |
|------|------|------|
| 2026-09-17 | 1.0 | 初始版本：基于黔行智导自动开发总控协议范式，适配智能广告基座学习平台（backend / android-app / ruoyi-admin-web / docs 四模块） |
| 2026-12-01 | 1.1 | 按当前 RuoYi 4.8.3 + agent-service 架构更新基线、模块、分支、质量门；新增“历史故障复盘与硬性防错规则”“已知未闭环问题”；push 改为用户确认后执行 |
| 2026-12-09 | 1.2 | 补部署方式与交付文档基线；新增部署文档/`.env.example`/compose 同步规则；补充忘记密码短信、部署配置核对等待办 |
| 2026-12-11 | 1.3 | 部署环境切到实验室 192.168.100.3 的 `lab-p161` 栈（1000/1001/1002/1003/1004）；新增 GitLab + Jenkins + 部署钩子 CI/CD 事实；`main` 改为发布基线；补充举报审核状态与 OSS/MinIO 存储口径 |
