# 自动化部署说明

## 架构

```
本地仓库 --git push--> GitHub category 分支（主分支 / 主来源；deploy 为发布基线）
                              |
                     cron 每 10 分钟（0:00-8:50）
                              |
                     deploy/auto-deploy.sh
                       git fetch origin category（走 mihomo 代理）
                       失败则回退 mirror -> 服务器裸仓库 /www/git/edu-learning-platform.git
                              |
                     deploy/deploy.sh       (构建 -> 打版本标签 -> 启动 -> 健康检查 -> 失败回滚)
                              |
                     deploy/maintenance.sh  (部署成功后清理日志/缓存/旧镜像)
```

服务器已由「只认本地裸仓库」改为 **GitHub 优先、裸仓库兜底**：

- 主来源：`origin` = `https://github.com/thousands-of-years-later/edu-learning-platform.git`，
  通过 `/etc/gitconfig` 的 `http.https://github.com.proxy = http://127.0.0.1:7890` 走 mihomo 代理；
- 兜底来源：`mirror` = `/www/git/edu-learning-platform.git`，GitHub 拉取失败时自动改拉它，
  保证代理节点抖动时定时部署不会卡死；
- 两个来源都失败才中止并推送「部署失败」通知，且不做任何代码变更。

## 常用命令

| 场景 | 命令 |
|---|---|
| 推送并部署（本地） | `git push origin deploy`（GitHub 为准；如需同步兜底仓库再执行 `git push server deploy`） |
| 立即检查并部署（服务器） | `bash /www/wwwroot/edu-smart-learning/deploy/auto-deploy.sh` |
| 强制重新部署 | 服务器：`cd /www/wwwroot/edu-smart-learning && bash deploy/deploy.sh` |
| 应用增量 SQL | `bash deploy/deploy.sh --sql 文件名.sql` |
| 手动清理 | `bash deploy/maintenance.sh` 或加 `--dry-run` 预览 |
| 查看部署日志 | `tail -f /var/log/edu-deploy.log` |
| 查看清理日志 | `tail -f /var/log/edu-maintenance.log` |

## 部署判定与通知

`auto-deploy.sh` 拉到新提交后会先判断改了什么：

| 变更内容 | 行为 |
|---|---|
| 有任意代码、配置、脚本改动 | 正常构建并部署 |
| 只有 `docs/` 目录、`*.md`、`deploy/README` | 只更新代码，**跳过重建**（省 5 分钟） |
| 没有新提交 | 直接退出，0 秒 |

每次部署会记录耗时（`[完成] 部署成功 xxx，耗时 N 秒`）。

部署结果可推送到群机器人（可选，不配就静默跳过）：

```bash
mkdir -p /etc/edu-deploy
cat > /etc/edu-deploy/notify.conf <<'EOF'
WEBHOOK_URL=https://open.feishu.cn/open-apis/bot/v2/hook/xxxxxxxx
NOTIFY_TYPE=feishu      # feishu | wecom | dingtalk
NOTIFY_ON=all           # all 或 fail（只在失败时通知）
EOF
chmod 600 /etc/edu-deploy/notify.conf
bash /www/wwwroot/edu-smart-learning/deploy/notify.sh "测试通知" "配置成功"
```

通知范围与日志：

- `deploy.sh`（手动部署）和 `auto-deploy.sh`（定时部署）在成功、构建失败、启动失败、回滚时都会发通知，两条路径都能收到
- 每次推送的实际返回（飞书/企微/钉钉的 JSON）记录在 `/var/log/edu-deploy-notify.log`，格式为 `时间 标题 -> {"code":0,...} [ok]`；失败会写 `[失败] 退出码 N`
- 通知发送失败不影响部署流程，只影响你能否收到消息

## 版本与回滚

- 每次构建自动打标签 `edu-learning-platform/backend:YYYYMMDD-HHMMSS`
- 保留最近 3 个版本，更早的在部署成功后由 `maintenance.sh` 删除
- 健康检查（`http://127.0.0.1:8080/api/v1/login` 返回 200/400/401）失败时，脚本自动回滚到上一个标签并重启
- 手工回滚：`docker tag edu-learning-platform/backend:<旧标签> edu-learning-platform/backend:latest`
  然后 `docker compose -p deploy -f deploy/docker-compose.yml up -d --no-build --force-recreate backend`

## 清理策略

| 对象 | 策略 |
|---|---|
| 应用日志 | 保留 30 天，每周日 03:00 清理 |
| 部署备份包 | 保留 30 天 |
| 容器日志 | 单文件 50MB、最多 3 个（compose 里 `logging` 配置） |
| 构建缓存 | 保留 72 小时 |
| 悬空镜像 | 删除 24 小时以上的 |
| backend 镜像 | 只保留最近 3 个版本 |

清理只在部署成功后执行，部署失败时保留现场便于排查。

## 代理与网络加速

服务器装了 mihomo（Clash Meta）常驻服务，只为本机的 git 和 docker 使用。

| 项 | 值 |
|---|---|
| 服务 | `systemctl status mihomo` / `restart mihomo` |
| 配置 | `/opt/mihomo/config.yaml`（权限 600，含节点凭据，不进仓库） |
| 代理端口 | `127.0.0.1:7890`（mixed，仅本机监听，防火墙未放行） |
| 控制面 | `127.0.0.1:9090`，需 `secret`（在配置文件里） |
| 作用范围 | git：`/etc/gitconfig` 已配 `http.https://github.com.proxy`；docker daemon 全局 |
| 当前选中节点 | `PROXY` 组 = 🇯🇵【亚洲】日本04丨测试（18.183.33.230:443，234 ms）；选择已持久化（`store-selected: true`） |

实测对比：

| 场景 | 直连 | 走代理 |
|---|---|---|
| 打开 github.com | 12 秒超时 | 0.2–0.6 秒 |
| `git ls-remote` | 40 秒超时 | 1 秒 |

常用操作：

```bash
bash /opt/mihomo/update-sub.sh      # 更新订阅节点（失败自动保留旧配置，不会断服务）
journalctl -u mihomo -n 30 --no-pager   # 看内核日志
```

docker 的代理在 `/etc/docker/daemon.json`，改动前的备份在 `/root/daemon.json.bak.*`；
已开 `live-restore`，但首次重启 daemon 仍会重启容器，所以改 docker 配置要挑时间。

注意事项：
- 订阅到期 2026-12-07，到期前更新订阅链接或续费
- 没有设置全局 `http_proxy`，容器内和 Maven 构建不会被带偏
- 节点池只有 2 个地址可达（日本04、新加坡02），香港/新加坡 Hysteria2 多数超时；节点失效时
  `auto-deploy.sh` 的 GitHub 拉取会失败，会自动回退 `mirror` 裸仓库，部署不中断但可能落后一个提交

## 注意事项

- 首次部署先执行 `cp deploy/.env.example deploy/.env`、`cp agent-service/.env.example agent-service/.env`，再替换其中的 `CHANGE_ME`；两个 `.env` 都不进仓库，服务器上保留原文件，`git reset --hard` 不会删它们
- 忘记密码相关变量已经在 `.env.example` 和 `docker-compose.yml` 中列出；当前 `PASSWORD_RESET_SMS_PROVIDER=log` 只写服务端日志，生产必须接入短信并把 `PASSWORD_RESET_DEV_RETURN_CODE` 设为 `false`
- compose 固定使用 `-p deploy`，保证数据卷名（`deploy_mysql-data` 等）不变
- `deploy/docker-compose.local.yml` 仅本地开发使用，服务器不加载
- 首次切换前的完整备份：`/root/edu-smart-learning-pre-git-20261110-1457.tgz`
