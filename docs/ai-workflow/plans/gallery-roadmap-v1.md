# 郁离云图库功能完善方案 v1

2026-11-30 · P0 和 P1 已在本地工作树实施。用户审阅 v1 后回复“好的帮我一步步实现”。本轮采用 v1 推荐的可见性、团队角色和空空间删除规则。第三期候选及上线前账号凭据迁移单独排期。

本方案把公共图库投稿者、个人空间用户和团队素材管理员作为主要使用者。当前已有文件及 URL 上传、分类标签筛选、图片审核、个人及团队空间、成员角色、批量编辑、空间统计、协作裁剪和 AI 扩图入口。优先级依据是用户能否安全地存图、找回图片、继续使用，以及功能对后续工作的依赖。尚无使用量和用户访谈数据来估算新增功能的需求强度。

## 第一期 · 修通现有主流程

| 顺序 | 当前工作树中的问题 | 建议改动与验收条件 |
| --- | --- | --- |
| 1. 账号与空间管理权限 | 个人中心和管理员共用用户更新接口。服务端核对操作者身份和目标用户后复制请求字段，其中包含角色。空间删除在管理页发起，服务端方法只删除空间记录，未见与管理权限、图片及成员关系对应的处理。 | 自助修改只允许昵称、头像和简介，角色变更单独授权。建议首版仅平台管理员可执行空间删除，含图片或其他成员时拒绝并说明原因，空团队的创建者关系随删除一致处理。验收覆盖本人改资料、后台改角色、普通用户被拒、取消删除、非空空间内容完整、操作失败可重试。 |
| 2. 上传、审核与查看 | 普通用户上传或编辑图片后会进入待审。普通用户的空间列表与公共列表都只查已通过，成员可能在刷新后找不到刚存的图片。公共详情则强制取登录用户，公共分支未按审核状态区分读者。 | 建议公共投稿审核后公开，私有空间内仅所有者及经授权的管理者可看，团队空间内按成员角色可见。首页、详情、直达分享与颜色搜索遵循同一可见性规则。以图搜图会调用第三方，建议首版仅对已通过的公共图开放，拒绝时不发出外部请求。用游客、作者、另一普通用户、团队成员和管理员分别验收。作者能查看自己的待审或退回投稿，其他普通用户只能看到通过的公共图。空间图保存后刷新仍在，空间外用户看不到。 |
| 3. 团队空间可创建、可管理 | 唯一初始化 SQL 只建了用户、图片和空间表，创建团队需要写入成员表。添加成员和空间分析会把长空间 ID 转成 JavaScript 数字。团队角色配置、前端删除按钮与服务端对上传者身份的限制也有差异。 | 补齐成员关系建库脚本，为已有库先核对结构及重复关系，再制定增量迁移。资源 ID 从路由到请求保持字符串。固定团队的浏览者、编辑者和管理员权限表，按钮与接口逐项对齐。用空库建团队，验证创建者角色；用两个相邻、超出安全整数范围的 ID 分别加人、查统计，确认命中正确空间；用同事上传的图片验收编辑及删除权限。 |
| 4. 环境切换与协作 | HTTP 请求写死本机地址，协作裁剪的 WebSocket 使用固定远端明文地址。两位成员可能在一个环境登录，却连接到另一个环境的协作服务。 | HTTP 与 WebSocket 从同一环境配置派生，HTTPS 使用 WSS。分别在本地与隔离的 HTTPS 环境验证两人打开同一张图、一方编辑另一方收到更新、断线释放编辑状态，且请求始终到达目标环境。 |

**定位依据**

- 自助资料和管理员编辑共用同一写入口。[个人中心](../../../yuli-cloud-gallery-web/src/pages/user/ProfilePage.vue) · [用户管理](../../../yuli-cloud-gallery-web/src/pages/admin/UserManagePage.vue) · [用户接口](../../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/controller/UserController.java) · [更新字段](../../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/model/dto/user/UserUpdateRequest.java) · [空间删除](../../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/controller/SpaceController.java)
- 空间详情对普通成员调用用户分页，上传、审核赋值和查询分布在两个后端类。[空间详情](../../../yuli-cloud-gallery-web/src/pages/SpaceDetailPage.vue) · [图片业务](../../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/service/impl/PictureServiceImpl.java) · [列表与详情](../../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/controller/PictureController.java)
- 成员关系、长 ID 和协作连接可分别从以下入口核对。[建库脚本](../../../yuli-cloud-gallery-server/sql/create_table.sql) · [创建团队](../../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/service/impl/SpaceServiceImpl.java) · [角色配置](../../../yuli-cloud-gallery-server/src/main/resources/biz/spaceUserAuthConfig.json) · [添加成员](../../../yuli-cloud-gallery-web/src/pages/admin/SpaceUserManagePage.vue) · [空间分析](../../../yuli-cloud-gallery-web/src/pages/SpaceAnalyzePage.vue) · [HTTP 配置](../../../yuli-cloud-gallery-web/src/request.ts) · [协作连接](../../../yuli-cloud-gallery-web/src/utils/pictureEditWebSocket.ts)

如果近期要开放真实用户注册，还应把账号凭据升级单列为上线前事项。当前后台创建账号使用固定初始口令，现有密码摘要使用固定盐的 MD5。建议改为一次性激活或首次设密，采用专用密码哈希，并在旧账号成功登录后逐步升级。单独验证旧用户首次登录、升级后再次登录、新建账号激活及口令重置。该项涉及鉴权和存量账号兼容，须独立评审。[创建账号](../../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/controller/UserController.java) · [密码存储与验证](../../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/service/impl/UserServiceImpl.java)

## 第二期 · 让作者找回投稿，让团队一次整理多张图

| 推荐顺序 | 最小可交付功能 | 用户验收 |
| --- | --- | --- |
| 1. 我的投稿 | 在个人中心增加本人公共投稿列表，按待审、通过、退回筛选。复用图片已有的审核状态和原因字段，后台退回时填写原因，作者可从列表打开原稿修改重提。作者查询按登录身份限定。 | 作者退出重进仍能找回退回稿并看到原因；修订后同一稿件回到待审，通过后公共图库只出现一条。另一普通账户看不到作者的待审列表和退回原因。 |
| 2. 本地多图导入与勾选编辑 | 空间上传支持多选和逐文件结果，复用单图上传、类型校验和配额逻辑，先限制并发并展示成功、失败、结果待确认三种状态。批量编辑前勾选目标并显示数量。现有后台“批量创建”服务于关键词抓取。 | 选十张图，混入无效文件和超额度场景，逐张能看结果；重试失败项时已成功的图不重复入库。网络中断且提交结果不明时先核对结果。勾选其中两张改标签，只改变这两张。 |
| 3. 自定义分类和标签可检索 | 上传页已支持自定义分类和标签，首页候选是固定清单。先支持输入已知分类、标签并保留筛选条件，后续按已公开图片生成候选。 | 给公共稿添加新标签，审核通过后另一账号能用该标签找到图片。私有空间独有标签不会出现在公共候选中。 |

第一项接在可见性规则之后，第二项接在空间权限与配额回归之后。上传队列与勾选范围可以先在前端落地；若需要服务端请求去重或跨设备恢复，再扩展接口与存储。[投稿状态](../../../yuli-cloud-gallery-web/src/components/PicturePublication.vue) · [管理员审核](../../../yuli-cloud-gallery-web/src/pages/admin/PictureManagePage.vue) · [文件上传](../../../yuli-cloud-gallery-web/src/components/PictureUpload.vue) · [抓取表单](../../../yuli-cloud-gallery-web/src/pages/AddPictureBatchPage.vue) · [批量编辑](../../../yuli-cloud-gallery-web/src/components/BatchEditPictureModal.vue) · [上传分类表单](../../../yuli-cloud-gallery-web/src/pages/AddPicturePage.vue) · [首页筛选](../../../yuli-cloud-gallery-web/src/pages/HomeView.vue)

## 第三期候选 · 按实际使用人群选择

| 适合优先做的场景 | 功能与边界 | 验收示例 |
| --- | --- | --- |
| 团队经常拉新人 | 可撤销、可过期的团队邀请。管理员限定空间与角色，受邀者登录后确认加入。 | 撤销或过期后不能加入，重复接受只产生一条成员关系。 |
| 用户反复查找同一批公共素材 | 收藏与个人收藏集。收藏只保存关联，读取时重新判断原图可见性。 | 跨设备可找回收藏；取消收藏不会删除原图，原图下架后不再从收藏展示内容。 |
| 团队有误删或反复换图需求 | 空间回收站与对象清理一起设计。当前删图释放额度并清理对象，成功替换后未见旧对象进入清理。首选保留期内占用容量，到期释放，清理前核对原图、预览和回收记录的引用。 | 可恢复期内原图和预览均可读，重复恢复不重复计额，共享对象不会提前清理；已清理的历史对象不能承诺恢复。 |
| 已有用户经常使用 AI 扩图 | 支持离开页面后找回任务、明确失败原因、手动应用结果。现有任务号保存在组件内。 | 刷新后找回同一任务，重复打开不重复生成，用户确认应用后才替换原图。 |

优先采集投稿被退回后能否成功重提、多图导入每批失败数，以及团队加人失败原因，再决定第三期投向。[团队加人入口](../../../yuli-cloud-gallery-web/src/pages/admin/SpaceUserManagePage.vue) · [删除与替换](../../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/service/impl/PictureServiceImpl.java) · [扩图任务](../../../yuli-cloud-gallery-web/src/components/ImageOutPainting.vue)

## 实施边界、回滚与验证

- **需业务确认的规则**包括游客是否可看已通过的公共详情、空间内上传是否即时对授权成员可见、编辑者能否删除同事图片，以及非空空间删除策略。若空间内容也需要审核，备选方案是让作者始终可见自己的待审图，并增设明确的空间审核入口。这样会增加审核者的日常工作量。
- **审批与回滚**按项目 Deep 流程分别审批授权、发布规则、成员表迁移、对象清理。各项分开交付，保留旧客户端必需字段。迁移先在隔离环境走空库初始化及已有数据升级，校验成员数、唯一关系和所有者，再切换应用。异常时停用新入口，保留数据并回退至已验证兼容版本；权限故障时关闭受影响操作。对象物理清理最后启用，先验证候选清单、保留期和备份恢复。
- **工程验收**先固定五类身份和图片状态的回归样本，覆盖同空间、跨空间、审核状态切换、复制链接、长 ID 及配额边界。对外部服务使用替身做自动化，再用隔离存储与两人浏览器会话验收真实上传和协作。分别在前端运行类型检查、静态检查和生产构建，后端运行相关单测与隔离集成测试。

### 方案制定时的基线

| 状态 | 命令或范围 | 结果 |
| --- | --- | --- |
| 通过 | 两个子仓库分别执行 `git status --short --branch`，使用 `rg` 与 `Get-Content` 核对路由、调用方、服务、SQL、测试与角色配置 | 以双方当前工作树为准，含未跟踪的页面和测试。 |
| 通过 | 前端 `.\node_modules\.bin\vue-tsc.cmd --noEmit --incremental false -p tsconfig.app.json` 和 `.\node_modules\.bin\tsc.cmd --noEmit --incremental false -p tsconfig.node.json` | 两项退出码均为 0。 |
| 失败 | 前端 `.\node_modules\.bin\oxlint.cmd .` | 退出码 1，在 `src/access.ts` 和 `src/router/index.ts` 共报告 4 个未使用的声明或参数。 |
| 通过 | 后端 JDK 17，`mvn.cmd --offline '-Dtest=GalleryPageTest,PictureUploadTest,SpaceAnalyzeServiceTest' test` | 分页与缓存 7 项、上传 3 项、空间统计 7 项，共 17 项通过，失败及跳过均为 0。 |
| 未运行 | 生产构建、全量集成测试、空库初始化、浏览器多角色联调、真实对象存储及 AI 调用 | 本次交付为仓库评估与方案。文中的业务断点来自调用链分析，已部署环境的行为和数据库现状待独立验证。 |

## P0、P1 实施与验收记录

用户入口为个人中心的“我的投稿”、空间上传页的“批量导入”、空间图片上的勾选框，以及公共图库筛选栏的自定义分类和标签。管理员在图片管理页填写退回原因。新建或编辑空间图后，授权成员可以立即查看；公共投稿在通过审核后才向游客展示。

| 状态 | 实际检查 | 结果 |
| --- | --- | --- |
| 通过 | 后端 JDK 17，临时独立 MySQL 8 和 Redis 配置，执行 `mvn.cmd --offline test` | 33 项通过，0 失败、0 错误、0 跳过。覆盖资料和成员权限、图片可见性、投稿审核、搜索绑定、缓存、上传、空间统计和协作会话。 |
| 通过 | 前端 `npm.cmd run build`、`.\node_modules\.bin\oxlint.cmd .` | 生产构建含类型检查通过。静态检查 0 错误、0 警告。Vite 提示主 JS 包超过 500 kB，gzip 后约 935 kB。 |
| 通过 | 在单独的 MySQL 实例执行初始化脚本，在模拟旧库连续两次执行成员迁移脚本 | 新库建出四张表及成员唯一索引。旧库补齐有效团队创建者关系，重复执行未产生额外记录。 |
| 通过 | 对接隔离数据库、Redis 和 Spring Boot 的 HTTP 接口验收 | 两个相邻且超出 JS 安全整数的空间 ID 能分别加人、查统计。验证了跨空间拒绝、非空删除保护、空空间关系清理、团队同事图片编辑与删除、本人退回稿重提及游客查看。MySQL 实测多标签交集及含逗号、引号、反斜杠、百分号和下划线的标签。 |
| 通过 | Edge 浏览器、两个独立登录环境、本地 HTTPS 代理 | 走通作者重提、筛选刷新、三张图勾选两张并核对落库。两位团队成员通过 WSS 编辑同一张图，接收到旋转事件，持锁连接异常断开后另一位成员可接管。多图队列使用模拟上传响应验证成功、失败重试、断线待确认及无效文件。 |
| 未运行 | 真实 COS 和 AI 服务、生产环境、跨实例协作广播 | 测试使用合成数据、本地图片和模拟对象存储。当前协作房间保存在服务实例的内存中。 |

### 运行与升级

- 本地 Vite 将同源 `/api`（包含 WebSocket 升级）代理到后端 8084。前端可通过 `VITE_API_BASE_URL` 指定 API 根址。独立前端域名需在后端 `gallery.allowed-origins` 中明确配置。HTTPS 反向代理需转发 WebSocket 升级并保留原始来源；在受信任的 TLS 终止代理后，可配置 Spring 的转发头支持。本轮 HTTPS 联调用本地证书验证。
- 空库使用后端初始化脚本。存量环境使用增量脚本，先检查成员表结构、重复成员和创建者角色，脚本开头列出了核对语句。迁移只在隔离库演练，生产库尚未执行。[初始化 SQL](../../../yuli-cloud-gallery-server/sql/create_table.sql) · [成员关系迁移](../../../yuli-cloud-gallery-server/sql/migrations/20261130_space_user.sql)
