# 郁离云图库

![郁离云图库标识](yuli-cloud-gallery-assets/branding/logo.png)

郁离云图库用于浏览和投稿公共图片，也支持个人与团队空间。前端页面、后端服务和品牌资源共用本目录下的 Git 仓库。

| 想做什么 | 图文说明 |
| --- | --- |
| 浏览图库、上传图片、查看审核结果或协作整理素材 | [前端使用说明](yuli-cloud-gallery-web/README.md) |
| 建库、启动 API、配置存储与运行测试 | [后端使用说明](yuli-cloud-gallery-server/README.md) |
| 选用 Logo、替换网页图标或核对导出尺寸 | [品牌资源使用说明](yuli-cloud-gallery-assets/README.md) |

## 首次配置

| 用途 | 从模板复制到本机 | 需要填写 |
| --- | --- | --- |
| 后端服务 | [application.example.yaml](yuli-cloud-gallery-server/config/application.example.yaml) → 后端 `src/main/resources/application.yaml` | 数据库账号和密码、密码盐，按需配置 Redis、对象存储与 AI 密钥 |
| 前端站点 | [.env.example](yuli-cloud-gallery-web/.env.example) → 前端 `.env.local` | 可选的公开 API、图片域名、网盘和联系地址。前端变量对浏览器可见 |
| 接口联调 | [http-client.env.example.json](yuli-cloud-gallery-server/httpTest/http-client.env.example.json) → 同目录 `http-client.private.env.json` | 测试账号会话、测试空间和图片 ID |

以上三个本机文件均已加入 Git 忽略规则。已有数据库请沿用原密码盐，以便原账号继续登录。

## 本地启动顺序

1. 按后端说明准备 Java 17、Maven、MySQL 和 Redis，配置本机连接并初始化数据库。在后端目录运行 `mvn spring-boot:run`，默认 API 根路径为 `http://127.0.0.1:8084/api`。
2. 在前端目录运行 `npm ci` 和 `npm run dev`，打开 Vite 在终端输出的地址。应用将本地 API 和协作连接代理给后端。
3. 品牌素材可以直接从资源目录预览。替换网页使用的文件后，刷新对应页面核对效果。

## 统一使用 Git

从根目录执行以下命令，可查看整个工程或按目录检查改动。

```powershell
git status --short
git diff -- yuli-cloud-gallery-web
git diff -- yuli-cloud-gallery-server
git status --short -- yuli-cloud-gallery-assets
```

在任意模块目录执行 `git rev-parse --show-toplevel`，都会返回本项目的最外层目录。前后端的包管理、启动和测试命令仍在各自模块内运行。[开发规范与验证入口](docs/ai-workflow/README.md)

迁移机器在 `.git/legacy-repositories/` 保留了前后端原始 Git 元数据，包括历史、引用和远程设置。需要查旧提交时，从根目录运行 `git --git-dir=.git/legacy-repositories/web.git log --oneline` 或 `git --git-dir=.git/legacy-repositories/server.git log --oneline`。这些本地备份随原工作区保存。
