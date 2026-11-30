# 郁离云图库项目索引

[工作区开发规则](../../AGENTS.md)适用于整个图库。项目采用的[星空舰队规范](policy.md)为 2026-11-25 的 v1.1。工作区根目录统一管理前端、后端、品牌资源及文档。可在根目录执行 `git diff -- yuli-cloud-gallery-web` 等命令按模块检查差异，在对应模块目录执行构建与测试。[项目总览与图文说明](../../README.md)

| 模块 | 从哪里开始 | 开发约定 |
| --- | --- | --- |
| [后端](../../yuli-cloud-gallery-server/) | [Spring Boot 入口所在包](../../yuli-cloud-gallery-server/src/main/java/com/ding/yulipicturewisdombackend/)下的 `controller`、`service`、`mapper` 分别处理请求、业务和持久化。[SQL](../../yuli-cloud-gallery-server/sql/) 与 [Mapper XML](../../yuli-cloud-gallery-server/src/main/resources/mapper/) 随相关数据契约一起检查。 | [pom.xml](../../yuli-cloud-gallery-server/pom.xml) 声明 Java 17、Spring Boot 3.2.5 和 MyBatis-Plus。参考阿里巴巴 P3C 黄山版，用中文 Javadoc 说明新增或改动的公共接口及其边界。 |
| [前端](../../yuli-cloud-gallery-web/) | [src](../../yuli-cloud-gallery-web/src/) 下的 `main.ts` 启动应用，`router` 注册页面，`stores` 管理状态，`services/api` 和 `request.ts` 对接后端。接口变更需核对两端字段和错误处理。 | [package.json](../../yuli-cloud-gallery-web/package.json) 声明 Vue 3、TypeScript、Vite 和 Node 版本要求。遵循现有 EditorConfig、Prettier、Oxlint 与 ESLint 配置。 |
| [品牌资源](../../yuli-cloud-gallery-assets/branding/README.md) | 资源说明列出原图、导出尺寸与网页引用方式。 | 修改网页标识时核对前端实际使用的静态文件和引用路径。 |

前端格式以 [.editorconfig](../../yuli-cloud-gallery-web/.editorconfig) 和 [Prettier 配置](../../yuli-cloud-gallery-web/.prettierrc.json) 为准，包括两空格缩进、LF、单引号及省略语句末尾分号。静态检查采用仓库的 [Oxlint](../../yuli-cloud-gallery-web/.oxlintrc.json) 和 [ESLint](../../yuli-cloud-gallery-web/eslint.config.ts) 配置，依赖的精确版本见 [package-lock.json](../../yuli-cloud-gallery-web/package-lock.json)。Java 和 SQL 采用的 P3C 版本及参考来源见[规范第 7 和第 12 节](policy.md)。

## 协作方式

主控郁离可使用当前环境实际提供的子代理并行调查、审查和验证。舰队代号与职责见[规范第 5 节](policy.md)。当前工作区复用原生子代理，尚未注册项目专属角色或安装项目专属 Skill。需要独立审查时记录实际分派和结果；缺少子代理时由主控复核，并在交付中注明。

## 验证入口

在下表所列目录运行命令，并记录本次结果。更改 UI 时还需按验收条件操作受影响的页面。

| 执行目录 | 目的 | 命令与前提 |
| --- | --- | --- |
| `yuli-cloud-gallery-web` | 检查前端代码 | 安装项目依赖后，运行 `.\node_modules\.bin\oxlint.cmd .` 做只读检查。已有 `npm run lint` 会自动改写文件。 |
| `yuli-cloud-gallery-web` | 启动、类型检查与构建 | `npm run dev` 启动本地页面。`npm run type-check` 检查类型，`npm run build` 执行类型检查和生产构建。 |
| `yuli-cloud-gallery-server` | 后端单测和集成测试 | 配置 Java 17 和 Maven 后用 `mvn test` 运行[现有测试](../../yuli-cloud-gallery-server/src/test/java/)。Spring 上下文测试需要可用的测试配置，Redis 用例会写入并删除测试键，应连接隔离的测试实例。当前检出缺少 Maven Wrapper 的 `.mvn/wrapper/maven-wrapper.properties`。 |

将 JDK 17 和 Maven 加入当前终端环境后，可在后端目录使用本地依赖缓存运行图片上传单测。该用例使用模拟的对象存储客户端。

```powershell
mvn --version
mvn --offline '-Dtest=PictureUploadTest' test
```
