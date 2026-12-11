# edu-learning-platform 学习平台

基于若依（RuoYi）4.8.3 二次开发的学习平台，包含课程学习、社区论坛、积分体系、积分商城和平台协议等模块，同时提供面向 App / 小程序 / H5 的 Token 鉴权 API。

## 技术栈

| 分类 | 选型 |
|---|---|
| 语言 | Java 17 |
| 框架 | Spring Boot 4.1.0、RuoYi 4.8.3 |
| 安全 | Apache Shiro 3.0.0（后台会话 + C 端 API Token） |
| 持久层 | MyBatis、MySQL 8.0 |
| 缓存/中间件 | Redis（Docker 编排中包含） |
| 文件存储 | 阿里云 OSS（可关闭，回退本地 `uploadPath`） |
| 智能体 | Python 3.12 + FastAPI（独立 `agent-service`） |
| 构建 | Maven（多模块） |
| 部署 | Docker Compose |

## 模块说明

| 模块 | 说明 |
|---|---|
| `ruoyi-admin` | 启动模块，包含后台管理 Controller 与全局配置 |
| `ruoyi-framework` | 框架核心：Shiro、拦截器、全局异常、数据源等 |
| `ruoyi-common` | 公共工具、统一响应、WebSocket 事件中心 |
| `ruoyi-system` | 若依系统管理（用户、角色、菜单、字典等） |
| `ruoyi-quartz` | 定时任务 |
| `ruoyi-generator` | 代码生成 |
| `learning-course` | 课程、章节、课程视频、课程下架/批量下架 |
| `learning-video` | 短视频 |
| `learning-community` | 社区论坛：帖子、话题、分类、关注、违禁词 |
| `learning-interation` | 互动：评论、点赞、收藏、通知 |
| `learning-user` | C 端用户、学习记录、积分、签到、通知 |
| `learning-api` | C 端 API（`/api/v1/**`）与 Token 鉴权 |
| `shopping` | 商城：积分商品、课程购物车/订单、收货地址、兑换码 |

## 主要功能

- **课程学习**：课程列表、章节、视频播放、学习进度、学习时长统计
- **课程交易**：课程购物车、订单确认、支付回调更新订单状态、课程下架/批量下架、课程删除申请审核
- **社区论坛**：发帖 / 列表 / 详情 / 评论 / 点赞收藏、话题、违禁词拦截、帖子审核
- **实时推送**：WebSocket 推送新帖、新评论、点赞收藏变化
- **用户体系**：C 端登录注册、Token 鉴权、个人资料、关注
- **账号安全**：登录态改密、忘记密码验证码申请/重置
- **积分体系**：签到、积分账户、积分明细、积分奖励
- **积分商城**：商品兑换、订单、收货地址
- **广告配置**：广告位、配置版本、匿名配置接口、领奖策略、后台广告管理（A 期）
- **平台协议**：用户协议、隐私政策等
- **后台管理**：若依后台，含内容审核、分类、违禁词、商城运营、广告配置的统一运营入口
- **智能体**：课程/社区 RAG 问答、学习数据查询、视频总结与字幕、PPT 生成、执行型 `/agent/act`、模型与 API Key 掩码配置

## 环境要求

- JDK 17
- Maven 3.8+
- MySQL 8.0
- Redis（仅部署编排使用，本地不强制）

## 本地启动

1. 准备数据库

   创建数据库 `learning_platform`，按需执行 `sql/` 下的建表脚本。使用 Docker 本地开发时，`deploy/init/local-schema.sql` 会在首次启动时自动初始化。

2. 配置数据库连接

   默认读取 `ruoyi-admin/src/main/resources/application-druid.yml`，可用环境变量覆盖：

   | 变量 | 说明 | 默认 |
   |---|---|---|
   | `LEARNING_DB_HOST` | 数据库地址 | `43.142.9.214` |
   | `LEARNING_DB_USER` | 数据库账号 | `edu_dev_03` |
   | `LEARNING_DB_PASSWORD` | 数据库密码 | 见配置文件 |
   | `SERVER_PORT` | 服务端口 | `80` |

   > **注意：默认数据库指向腾讯云生产库。** 本地开发前必须显式设置 `LEARNING_DB_HOST=127.0.0.1`（或本地 MySQL 地址），否则启动后的增删改会直接落到生产库。

3. 构建并启动

   ```bash
   mvn -DskipTests package
   java -jar ruoyi-admin/target/ruoyi-admin.jar
   ```

   或直接运行 `com.ruoyi.RuoYiApplication`。

4. 访问

   后台：`http://localhost:8080`（本地端口被占用时可设 `SERVER_PORT=8080`）

## 鉴权约定

- **后台**：Shiro 会话登录，账号密码登录后使用 Cookie。
- **C 端 API**：`/api/v1/**`，请求头携带 Token：

  ```
  Authorization: Bearer <token>
  # 或
  token: <token>
  ```

  Token 存于 `learning_api_token` 表，通过 `/api/v1/login` 获取。

忘记密码走两步：

1. `POST /api/v1/password/forgot/code`，请求体 `{"phone":"已注册手机号"}`，申请 6 位验证码；
2. `POST /api/v1/password/forgot/reset`，请求体 `{"phone":"...","code":"123456","newPassword":"...","confirmPassword":"..."}`。

当前默认 `PASSWORD_RESET_SMS_PROVIDER=log`，验证码只写服务端日志，尚未接真实短信。联调可设 `PASSWORD_RESET_DEV_RETURN_CODE=true` 从响应 `devCode` 取码；生产必须接短信并改回 `false`。

## WebSocket

论坛实时推送端点：

```
ws://<host>/ws/forum?token=<api_token>
```

客户端消息：

```json
{"action":"subscribe","topics":["forum:all","post:123"]}
{"action":"unsubscribe","topics":["post:123"]}
{"action":"ping"}
```

服务端事件：`post.created`、`comment.created`、`like.changed`、`favorite.changed`、`pong`、`error`。

主题：`forum:all`（全站新帖）、`post:{id}`（单帖评论/点赞）、`user:{id}`（仅本人可订阅）。

## 部署

部署相关脚本在 `deploy/`：

| 文件 | 用途 |
|---|---|
| `deploy/docker-compose.yml` | MySQL / Redis / 后端 / 智能体编排 |
| `deploy/.env.example` | 部署环境变量模板，复制为 `deploy/.env` 后填写 |
| `agent-service/.env.example` | 智能体环境变量模板，复制为 `agent-service/.env` 后填写 |
| `deploy/start-local.ps1` | 本地 Docker 开发环境启动 |
| `deploy/deploy.sh` | 服务器构建部署（含健康检查与回滚） |
| `deploy/auto-deploy.sh` | 定时拉取并部署 |
| `deploy/README-deploy.md` | 服务器自动部署细节 |
| `../智能广告基座（学习平台）项目部署文档.docx` | 面向交付/验收的完整部署文档（服务器、数据库、智能体、备份与故障处理） |

## CI/CD（GitLab + Jenkins + 192.168.100.3）

代码托管与流水线在 `192.168.100.247`，运行环境固定在 `192.168.100.3`，两者分离。

| 环节 | 地址 / 位置 |
|---|---|
| GitLab | `http://192.168.100.247:5000/lab-leaders/u112.git`（主分支 `main`，受保护，不允许强推） |
| Jenkins | `http://192.168.100.247:4000/job/leader-u112/`（账号 `u112`） |
| 构建与运行 | `192.168.100.3`，Docker Compose 项目 `lab-p161`，后端 `1000`、智能体 `1001`、MySQL `1002`、MinIO `1003/1004` |

流水线分三段，脚本见根目录 `Jenkinsfile`：

1. **检出代码**：从 GitLab `main` 拉取，记录提交号到 `build-info.txt`。
2. **构建并部署**：`curl` 调用 `.3` 上的部署钩子 `http://192.168.100.3:7180/deploy`（请求头 `X-Deploy-Token`）。钩子执行 `~/jenkins/deploy-from-git.sh`：`git reset --hard origin/main` → 容器内 Maven 构建（`maven:3.9-eclipse-temurin-17`，跳过测试）→ 替换 `services/backend/app.jar` → `docker compose -p lab-p161 up -d --build --no-deps backend`。
3. **线上验收**：轮询 `http://192.168.100.3:1000/api/v1/login`，返回 200/400/401 视为就绪，否则失败。

触发方式：`Jenkinsfile` 里 `triggers { pollSCM('H/5 * * * *') }`，每 5 分钟检查一次 `main`，有新提交自动构建部署，也可在 Jenkins 页面手动「立即构建」。

部署侧约定：

- 部署脚本、钩子、日志都在 `.3` 的 `~/jenkins/`：`deploy-from-git.sh`、`deploy-hook.py`、`deploy.log`、`hook.log`、`hook.token`（仅本机可读）。
- 钩子以 systemd 用户服务 `deploy-hook.service` 常驻（已开启 linger，开机自启），监听 `7180`。
- 只改文档（`*.md`、`docs/`、`Jenkinsfile`）不会重建镜像，脚本输出 `SKIP-DOCS`。
- 源码检出目录 `~/jenkins/repo`，Maven 本地仓库缓存 `~/.m2-ci`，构建产物约 97 MB。
- 回滚：`cd ~/jenkins/learning-platform && git -C ~/jenkins/repo reset --hard <上一个提交> && bash ~/jenkins/deploy-from-git.sh`，或直接重跑旧提交对应的 Jenkins 构建。

## 跨电脑开发交接

> 换电脑、换人接手或 AI 接管时先读本节。完整上下文见与仓库同级的 `CLAUDE_PROJECT_HANDOFF.md`，硬性规则与历史故障库见同级 `AUTO_DEV_RULES.md`。

### 1. 代码与文档位置

| 内容 | 位置 |
|---|---|
| 代码仓库 | `edu-learning-platform/`（本目录） |
| 自动开发规则 | 同级 `../AUTO_DEV_RULES.md` |
| 跨电脑交接文档 | 同级 `../CLAUDE_PROJECT_HANDOFF.md` |
| 数据库设计 | 同级 `../完整数据库设计_全模块_v3.md` |
| 项目部署文档 | 同级 `../智能广告基座（学习平台）项目部署文档.docx` |
| 智能体接口契约 | `docs/智能体接口契约.md` |
| 部署说明 | `deploy/README-deploy.md` |

### 2. 环境要求

- JDK 17
- Maven 3.8+
- MySQL 8.0（`utf8mb4`）
- Redis（Docker 编排使用；本地单机启动不强制）
- Node.js（仅小程序/前端工具链需要，后端不依赖）
- Docker + Docker Compose（部署 p01 或腾讯云时需要）

当前 Windows 开发机上部分工具不在 `PATH`，需要全路径调用：

```powershell
# Maven
D:\apache-maven-3.9.11\bin\mvn.cmd
# Git
D:\Git\cmd\git.exe
# SSH / SCP
C:\Windows\System32\OpenSSH\ssh.exe
C:\Windows\System32\OpenSSH\scp.exe
```

换电脑后按实际安装位置调整，不要假设 `mvn`、`git`、`ssh` 能直接执行。

### 3. 本地启动（不要连生产库）

```powershell
# 1. 显式指向本地库，避免默认配置连到腾讯云生产库
$env:LEARNING_DB_HOST = '127.0.0.1'
$env:LEARNING_DB_USER = 'root'
$env:LEARNING_DB_PASSWORD = '<本地密码>'
$env:SERVER_PORT = '8080'

# 2. 构建
D:\apache-maven-3.9.11\bin\mvn.cmd -s deploy/maven-settings.xml -B package -pl ruoyi-admin -am -DskipTests

# 3. 启动
java -jar ruoyi-admin\target\ruoyi-admin.jar
```

访问 `http://localhost:8080/login`。本地库需要先建 `learning_platform` 并导入 `sql/` 或 `deploy/init/local-schema.sql`。

> `application-druid.yml` 的默认数据库地址是腾讯云生产库。不设置 `LEARNING_DB_HOST` 就启动，读写会落到生产环境。

### 4. 服务器与环境

| 环境 | 访问地址 | 登录方式 | 代码/部署目录 | 说明 |
|---|---|---|---|---|
| 本地 | `http://localhost:8080` | `admin`（密码见本地初始化脚本） | 本仓库 | 开发自测，必须覆盖数据库地址 |
| p01 测试服 | `http://192.168.100.3:1000` | `admin`（密码见部署环境） | `/mnt/A/p01` | 第 01 组测试服；`p01-backend` / `p01-mysql` / `p01-agent` / `p01-redis` |
| 腾讯云生产 | `http://43.142.9.214:8080` | 管理员账号见密码管理器 | `/www/wwwroot/edu-smart-learning` | `edu-backend` / `edu-agent` / `edu-mysql` / `edu-redis`，定时部署 |

服务器 SSH 端口、私钥路径、数据库密码、OSS/模型密钥都不写入仓库，统一放在本机 `deploy/.env`、服务器 `.env` 或密码管理器里。

### 5. 首次接手步骤

1. `git clone` 仓库，切换到 `category` 分支；
2. 安装 JDK 17、Maven，配置 `deploy/maven-settings.xml` 需要的镜像；
3. 准备本地 MySQL，建 `learning_platform`，导入 `sql/` 或 `deploy/init/local-schema.sql`；
4. 按上一节设置 `LEARNING_DB_*` 环境变量，构建并启动；
5. 打开 `/login`，用 `admin` 账号登录，确认 `/index`、`/system/main` 正常；
6. 读 `../AUTO_DEV_RULES.md` 的“当前项目基线”和“历史故障复盘”，再开始改代码；
7. 需要联调智能体时，确认 `agent-service` 已启动、`AGENT_BASE_URL` / `AGENT_INTERNAL_TOKEN` 已配置。

### 6. 常用命令

**本地构建**

```powershell
cd D:\实训\项目\edu-learning-platform
D:\apache-maven-3.9.11\bin\mvn.cmd -s deploy/maven-settings.xml -B package -pl ruoyi-admin -am -DskipTests
```

产物：`ruoyi-admin/target/ruoyi-admin.jar`。

**p01 部署**

```powershell
# 上传（先备份服务器旧包）
C:\Windows\System32\OpenSSH\ssh.exe -i <p01私钥> -p 5422 hk@192.168.100.3 `
  "cp /mnt/A/p01/build/ruoyi-admin.jar /mnt/A/p01/build/ruoyi-admin.jar.bak.$(date +%Y%m%d-%H%M%S)"

C:\Windows\System32\OpenSSH\scp.exe -i <p01私钥> -P 5422 `
  ruoyi-admin\target\ruoyi-admin.jar hk@192.168.100.3:/mnt/A/p01/build/ruoyi-admin.jar

# 重建镜像并重启（compose 里 backend 只有 image，没有 build 段）
C:\Windows\System32\OpenSSH\ssh.exe -i <p01私钥> -p 5422 hk@192.168.100.3 `
  "cd /mnt/A/p01 && docker build -t p01-backend:latest build && docker compose -f p01-docker-compose.yml up -d backend"
```

**腾讯云部署**

```bash
# 本地推送到 category 后，服务器拉取并部署
git push origin category
ssh -p 22022 root@43.142.9.214 "bash /www/wwwroot/edu-smart-learning/deploy/deploy.sh"
```

`deploy/auto-deploy.sh` 在每天 0:00–8:50 每 10 分钟拉取 `category` 并部署；只改 `docs/`、`*.md` 时会跳过镜像重建。

### 7. 当前状态（2026-12-09）

- 当前开发分支：`category`；发布基线：`deploy`；`master` 为历史分支，不再直接提交。
- 课程交易：课程购物车、订单确认、支付后生成订单已落地；课程支持下架/批量下架，课程删除申请进入学习管理审核模块。
- 广告配置：A 期广告位、配置版本、匿名配置接口、领奖策略和后台广告管理已落地。
- 账号安全：登录态改密、忘记密码申请验证码/重置接口已实现；短信通道未接，当前验证码只写服务端日志，生产上线前必须接入真实短信并关闭 `dev-return-code`。
- 部署：新增 `deploy/.env.example`，补充忘记密码相关环境变量；交付级部署文档见 `../智能广告基座（学习平台）项目部署文档.docx`。
- 发布状态：上述课程交易、广告配置、忘记密码改动当前在 `category` 分支；腾讯云仍为 `42154688`，正式发布以 `deploy` 分支部署结果为准。
- p01：后台界面第一轮清理完成，登录页/首页/侧栏已去掉若依品牌；系统管理只保留用户、角色、通知公告、日志；`ruoyi.demoEnabled=false`，实例演示入口已关闭。
- 腾讯云：后端已同步到 `42154688`，后台 UI 与菜单 SQL 已生效，`edu-backend` healthy。
- 未闭环问题见 `../AUTO_DEV_RULES.md` 的“已知未闭环问题”表。

### 8. 跨电脑注意事项

- 不要用 `git add -A`；只提交明确修改的文件。
- 默认只 commit，不自动 push；push 前由用户确认。
- PowerShell 不支持 `<` 重定向，远端执行 SQL 要先 `scp` 再 `docker exec -i`。
- MySQL 初始化脚本只在空数据卷时执行，已有库改表必须手工执行 SQL 并复核。
- 构建成功不等于部署成功：要检查容器启动时间、jar 时间、页面实际内容。
- p01 和腾讯云是两套环境，改完 p01 不代表生产已更新。
- 服务器 `.env` 不完整会导致后端用空密码启动并反复重启，重建容器前先核对键是否齐全。

### 9. 文档索引

| 文档 | 用途 |
|---|---|
| `../AUTO_DEV_RULES.md` | 自动开发硬规则、质量门、历史故障复盘 |
| `../CLAUDE_PROJECT_HANDOFF.md` | 跨电脑交接、环境、部署、已知问题 |
| `../完整数据库设计_全模块_v3.md` | 数据库权威设计 |
| `../智能广告基座（学习平台）项目部署文档.docx` | 交付/验收用部署文档 |
| `docs/智能体接口契约.md` | C 端/智能体接口契约 |
| `deploy/README-deploy.md` | 腾讯云自动部署细节 |

## 分支约定

| 分支 | 用途 |
|---|---|
| `category` | 主开发分支，日常功能合并到这里 |
| `deploy` | 发布基线，服务器部署以它为准 |

提交代码请推到 `category`，发布时再同步到 `deploy`。

## 目录结构

```
edu-learning-platform/
├── ruoyi-admin/           # 启动模块
├── ruoyi-framework/       # 框架核心
├── ruoyi-common/          # 公共工具 + WebSocket 事件中心
├── ruoyi-system/          # 系统管理
├── learning-course/       # 课程
├── learning-video/        # 短视频
├── learning-community/    # 社区论坛
├── learning-interation/   # 评论/点赞/收藏/通知
├── learning-user/         # 用户/学习记录/积分
├── learning-api/          # C 端 API 与 Token 鉴权
├── shopping/              # 积分商城
├── agent-service/         # Python 智能体服务（RAG/ASR/PPT/act）
├── docs/                  # 接口契约与项目文档
├── sql/                   # 各模块建表与初始化 SQL
├── deploy/                # Docker 与部署脚本
└── pom.xml
```
