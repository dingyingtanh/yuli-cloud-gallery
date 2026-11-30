# 郁离云图库 · 后端

郁离云图库提供公共图片投稿与审核、个人空间、团队素材管理及协作裁剪。后端使用 Java 17、Spring Boot 3.2.5 和 MyBatis-Plus。前端与后端通过 HTTP 交换数据，团队裁剪使用 WebSocket。本文命令均从 `yuli-cloud-gallery-server` 目录执行，终端示例使用 PowerShell 7。

![本地请求流程：浏览器或 PowerShell 访问图库 API，MySQL 保存图片元数据，Redis 保存会话与缓存，上传及 AI 功能分别访问 COS 和 DashScope。](docs/images/backend-request-flow.png)

## 准备本地环境

| 依赖 | 用途 | 开始前检查 |
| --- | --- | --- |
| JDK 17、Maven | 编译、测试与启动 Spring Boot | `java -version`、`mvn -version`，后者输出的 Java 版本也应为 17 |
| MySQL | 保存用户、图片、空间及成员关系 | 准备独立的开发库，以及只用于该库的账号 |
| Redis | 保存登录会话和公共列表缓存 | 确认开发实例地址、端口及认证方式 |
| 腾讯云 COS、阿里云 DashScope | COS 负责图片文件，DashScope 负责 AI 扩图 | 按要联调的功能配置测试桶和授权密钥 |

### 初始化数据库

**全新开发库。** 从当前目录进入 MySQL 客户端，执行下面的 SQL。建库脚本会选择 `yuli_cloud_gallery`，建立 `user`、`picture`、`space`、`space_user` 四张表。脚本中部分建表语句要求目标库为空。[建库脚本](sql/create_table.sql)

```sql
SOURCE sql/create_table.sql;
SHOW TABLES;
```

**已有数据库升级。** 先备份目标库，在副本中确认当前数据库名和成员表结构。若已有 `space_user`，先运行迁移文件开头的只读查询，核对字段、索引、重复成员和创建者角色。发现差异时应针对实际数据设计修复；`CREATE TABLE IF NOT EXISTS` 会保留已有表结构。核对后在选定的库执行增量脚本，为仍有效的团队补上缺失的创建者管理员关系，并复核现有成员角色。[成员表增量脚本](sql/migrations/20261130_space_user.sql)

```sql
USE `yuli_cloud_gallery`;
SELECT DATABASE();
SOURCE sql/migrations/20261130_space_user.sql;
```

### 配置与启动

全新检出时，从公开模板建立本机配置。下面的命令只在目标文件缺失时复制，适用于已有本机配置的开发目录。[配置模板](config/application.example.yaml)

```powershell
if (-not (Test-Path -LiteralPath './src/main/resources/application.yaml')) {
  Copy-Item -LiteralPath './config/application.example.yaml' -Destination './src/main/resources/application.yaml'
}
```

| 环境变量 | 用途 |
| --- | --- |
| `GALLERY_DB_URL`、`GALLERY_DB_USER`、`GALLERY_DB_PASSWORD` | 数据库连接串、账号和密码。默认目标为本机 3306 端口的 `yuli_cloud_gallery` |
| `GALLERY_PASSWORD_SALT` | 必填。新库生成并妥善保存随机值，例如用 PowerShell 7 执行 `[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`。已有库沿用旧值，否则已有账号的密码校验会失败 |
| `GALLERY_ADMIN_CREATED_USER_PASSWORD` | 使用管理员代建账号时，设置至少 8 位的初始密码。普通用户自行注册可留空 |
| `GALLERY_REDIS_HOST`、`GALLERY_REDIS_PORT`、`GALLERY_REDIS_PASSWORD` | Redis 地址及认证。模板默认连接本机 6379 |
| `GALLERY_COS_HOST`、`GALLERY_COS_REGION`、`GALLERY_COS_BUCKET` | 测试桶访问域名、地域及完整桶名 |
| `GALLERY_COS_SECRET_ID`、`GALLERY_COS_SECRET_KEY` | 真实文件上传、图片替换及清理操作所需的 COS 授权 |
| `GALLERY_AI_API_KEY` | 调用 AI 扩图接口所需的 DashScope 密钥 |

可以先用模板中的云服务占位配置联调账号、查询和空间成员功能。真实上传需要测试桶可写并可读取返回的资源 URL；真实扩图需要模型访问权限。请在本机环境变量或已忽略的本机配置中填写实际值。

```powershell
$env:GALLERY_DB_USER = Read-Host '开发数据库账号'
$env:GALLERY_DB_PASSWORD = Read-Host '开发数据库密码' -MaskInput
$env:GALLERY_PASSWORD_SALT = Read-Host '此数据库使用的密码盐' -MaskInput
mvn spring-boot:run
```

默认 API 根地址为 `http://localhost:8084/api`。服务启动后，可以打开接口文档查看参数和返回结构。Vue 开发服务器默认代理同源的 `/api` 请求，团队协作连接使用同一目标下的 `/ws/picture/edit`。使用独立前端域名时，对齐 HTTP 与 WebSocket 的允许来源配置 `gallery.allowed-origins`。[本地 Swagger UI](http://localhost:8084/api/swagger-ui.html) · [应用入口](src/main/java/com/ding/yulipicturewisdombackend/YuliPictureWisdomBackendApplication.java)

## 联调一条投稿流程

使用 IntelliJ HTTP Client 时，将[变量示例](httpTest/http-client.env.example.json)复制为同目录的 `http-client.private.env.json`，选择 `local` 环境。将五个角色的 `*Cookie` 分别填为对应测试账号登录后的完整 Cookie 请求头值。把 `0` 换为开发库中的实际 ID，`*MemberUserId` 对应用户主键，`*SpaceUserId` 对应成员记录主键；URL 上传用例还需要一个可读取的测试图片地址。批量修改和删除用例请逐条选择测试数据运行。[图片请求](httpTest/picture.http) · [空间成员请求](httpTest/space_user.http)

先读公共图库分类，再在开发库用测试账号登录，最后使用同一会话查看本人投稿。接口返回体中的 `code` 为 `0` 表示成功。普通账号也可读取分类；`/health` 是管理员接口。

```powershell
$api = 'http://localhost:8084/api'
Invoke-RestMethod "$api/picture/tag_category"

$account = Read-Host '测试账号'
$password = Read-Host '测试密码' -MaskInput
$form = @{ userAccount = $account; userPassword = $password }

# 新开发库可先注册测试账号。账号至少 4 位，密码至少 8 位。
# Invoke-RestMethod -Method Post -Uri "$api/user/register" -Body ($form + @{ checkPassword = $password })

Invoke-RestMethod -Method Post -Uri "$api/user/login" -Body $form -SessionVariable gallerySession
Invoke-RestMethod -Uri "$api/user/get/lgoin" -WebSession $gallerySession
Invoke-RestMethod -Method Post -Uri "$api/picture/my/submissions" -WebSession $gallerySession `
  -ContentType 'application/json' -Body '{"current":1,"pageSize":10}'
```

`/user/get/lgoin` 是当前客户端使用的登录态查询路径。注册、登录使用表单参数；本人投稿分页使用 JSON。以下路径均相对于 `/api`，复制图片或空间 ID 时保留原字符串，以免大整数精度丢失。[用户接口](src/main/java/com/ding/yulipicturewisdombackend/controller/UserController.java) · [图片接口](src/main/java/com/ding/yulipicturewisdombackend/controller/PictureController.java)

| 用户操作 | 请求 | 验证结果 |
| --- | --- | --- |
| 读取公共图库 | `POST /picture/list/page/user?current=1&pageSize=10` | 公共数据集仅包含已审核通过的图片 |
| 上传公共投稿或空间图片 | `POST /picture/upload`，multipart 文件字段 `file`，空间上传附带 `spaceId` | 返回图片 ID；作者可在本人投稿中找到公共稿，授权成员可在所属空间找到空间图 |
| 查看退回意见 | `POST /picture/my/submissions`，JSON 附加 `"reviewStatus": 2` | 当前作者可读取自己的退回稿及原因 |
| 审核公共投稿 | 管理员调用 `POST /picture/review`，JSON 包含 `id`、`reviewStatus`、`reviewMessage` | 通过后可由游客查看；退回时填写的原因提供给作者 |
| 打开图片 | `GET /picture/get/vo?id=图片ID` | 公共图片按审核状态和身份判断，空间图片按所属空间权限判断 |
| 协作裁剪 | 两位有编辑权限的成员打开同一团队图片，使用 `/ws/picture/edit?pictureId=图片ID` 建立连接 | 持有编辑权的连接发送旋转、缩放动作，另一端收到更新；持锁连接关闭后可重新申请 |

## 验证与定位

下面的定向测试覆盖图片上传、图库筛选、账号管理、空间统计、图片可见性及协作会话，使用替身验证外部依赖边界。首次构建需要本机可解析 Maven 依赖；已有完整依赖缓存时可加 `--offline`。

```powershell
mvn "-Dtest=GalleryPageTest,GalleryFilterTest,PictureVisibilityTest,PictureUploadTest,SpaceAnalyzeServiceTest,AccountManagementTest,PictureCollaborationTest,PictureEditAccessTest" test
```

全量 `mvn test` 还包含 Spring 上下文和 Redis 集成用例。运行前请确认配置指向隔离测试环境，Redis 用例会写入并删除测试键。检查真实文件下载、外部扩图或双人协作时，还需要对应的服务和浏览器会话。[后端测试目录](src/test/java/com/ding/yulipicturewisdombackend)

| 现象 | 优先核对 |
| --- | --- |
| 服务能启动，登录或投稿查询失败 | MySQL 连接、建表结果、Redis 实例、客户端是否带回登录会话 Cookie |
| 图片可查询，上传失败 | COS 桶名与地域、密钥权限、文件格式、尺寸和空间剩余配额 |
| 团队协作连接失败 | 两个账号的团队角色、图片所属空间、反向代理的 WebSocket 升级，以及 HTTPS 页面使用的 WSS 地址 |

接口入口在 `controller`，空间权限与协作在 `manager`，持久化查询在 `mapper` 及对应的 XML 文件。公共投稿的审核与可见性、空间图片配额及编辑行为主要由图片服务维护。[业务服务](src/main/java/com/ding/yulipicturewisdombackend/service) · [权限与协作](src/main/java/com/ding/yulipicturewisdombackend/manager) · [Mapper XML](src/main/resources/mapper)
