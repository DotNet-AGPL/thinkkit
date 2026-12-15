# ThinkKit

企业级全栈 Web 应用：一套 Vue 3 前端 + 两套平行后端（.NET 11 / Java 21）。

两套后端实现同一套 API 契约、功能对等，**部署时由使用者自行选择其中一种**；前端通过同一套 `/api` 接口对接，切换后端无需改动前端。

## 核心功能

- RBAC 权限管理（角色 / 菜单 / 岗位 / 组织范围）
- 组织架构管理（多级部门、多部门任职）
- 菜单与按钮级权限、在线用户与强制下线
- 日志审计（登录历史、操作日志）
- BI 报表（可视化配置、多表关联、导出）
- 文件管理（业务文件 / 个人文件）
- 公告管理
- 数据管理（表浏览 + SQL 操作台，含写前自动备份与审计）
- AI 助手（对话 / 运维 / 模型通道池，.NET 与 Java 双实现）
- SCD2 版本化（关旧开新，可回溯历史）

## 技术栈

| 层 | 技术 |
|---|---|
| 前端 | Vue 3.5 + TypeScript 5.9 + Vite 7.3 + Element Plus 2.13 + Pinia |
| 后端 A（.NET） | .NET 11 + ASP.NET Core Minimal API + EF Core |
| 后端 B（Java） | Spring Boot 3.5 + Java 21 + MyBatis-Plus |
| 数据库 | SQLite（默认，单机文件库）；.NET / Java 均可选 PostgreSQL |
| 认证 | JWT（.NET：ASP.NET Identity；Java：Spring Security） |
| 接口文档 | .NET：ASP.NET OpenAPI；Java：SpringDoc OpenAPI (Swagger) |

两套后端二选一即可，不需要同时部署。

## 项目结构

```
thinkkit/
├── vue-app/            # 前端应用 (Vue 3)
├── dotnet-service/     # 后端服务 (.NET / ASP.NET Core)
├── java-service/       # 后端服务 (Spring Boot)
├── miniprogram/        # 微信小程序（account/ = 独立子项目）
├── docs/               # 项目文档
├── deploy_out_java/    # Java 打包输出（构建生成）
├── deploy_out_dotnet/  # .NET 打包输出（构建生成）
├── deploy_out_all/     # 双后端汇总镜像（build-all 生成）
├── build-java-vue.bat  # Java + Vue 打包
├── build-dotnet-vue.bat # .NET + Vue 打包
└── build-all.bat       # 双后端分别打包并汇总（前端只构建一次）
```

## 快速开始

### 开发环境

**前端**：
```bash
cd vue-app && npm install && npm run dev    # http://localhost:5173/static/
```

前端 dev 的 `/api`、`/files` 默认代理到 `http://localhost:5000`（.NET），联调 Java 时把 `vue-app/vite.config.ts` 的 `proxy.target` 改成 `http://localhost:8080`。

**后端（二选一）**：

.NET：
```bash
# 环境要求：.NET 11 SDK
# SQLite（首次启动自动建库，账号 admin/123456）
cd dotnet-service
dotnet run --project src/Presentation/WebApi --urls http://localhost:5000
```

Java：
```bash
# 环境要求：JDK 21+、Maven 3.9+（pom 的 enforcer 与构建脚本都会校验，版本不符直接报错）
# SQLite（首次启动自动建库，账号 admin/123456）
cd java-service && mvn spring-boot:run       # http://localhost:8080/api
```

**PostgreSQL（可选）**：

- .NET：`Database:Provider` 设为 `Postgres`，配置 `ConnectionStrings:Postgres`；首次启动由 EF `EnsureCreated` 建表
- Java：`--spring.profiles.active=pg`，连接信息见 `application-pg.yml`（`APP_PG_URL` / `APP_PG_USERNAME` / `APP_PG_PASSWORD`）；首次启动自动执行 `db/init-pg.sql` 建表 + 种子

**小程序**：
使用微信开发者工具打开 `miniprogram/account/` 目录

### 构建部署

```bash
build-dotnet-vue.bat    # .NET + Vue   → deploy_out_dotnet/WebApi/
build-java-vue.bat      # Java + Vue   → deploy_out_java/（jar + wwwroot/static/）
build-all.bat           # 双后端打包并汇总 → deploy_out_all/{java,dotnet}
```

三个脚本均支持 `--no-vue` 复用已有 `vue-app/dist`（`build-all` 内部即用此参数，前端只构建一次）。
Linux/macOS 使用同名 `.sh` 脚本。

## API 文档

- Java（SpringDoc）：http://localhost:8080/swagger-ui.html（设置 `context-path=/api` 时为 `/api/swagger-ui.html`）
- .NET（ASP.NET OpenAPI）：http://localhost:5000/openapi/v1.json

## 微信小程序

代码位置：`miniprogram/account/`（`miniprogram/` 按「一个子目录 = 一个独立小程序」组织）

> 该客户端目前为独立保留件：后端对应的绑定 / 扫码登录 / 登录历史接口已随第三方登录模块一并下线。

开发：使用微信开发者工具打开 `miniprogram/account/` 目录

## 交流

扫码加微信（添加时请备注 ThinkKit）：

<img src="docs/images/wechat-xh.png" alt="微信二维码" width="240" />

## 文档

- [AGENTS.md](AGENTS.md) - 详细项目说明
- [Swagger 学习](docs/swagger.md)
- [实体模型设计](docs/实体模型设计.md)

## License

ThinkKit 以 **GNU Affero General Public License v3.0 or later（AGPL-3.0-or-later）** 发布，全文见 [LICENSE](LICENSE)。

Copyright (C) 2026 ThinkKit contributors

要点（非法律意见，以 LICENSE 原文为准）：

- 可自由使用、修改、分发，修改后的衍生作品须同样以 AGPLv3 开源并保留版权声明
- **网络服务条款（第 13 条）**：若你把它作为网络服务对外提供，必须向使用者提供获取完整源码的方式
  （部署时建议在页脚或「关于」页放一个源码仓库链接）
- 本项目按「现状」提供，不附带任何担保

如需采用其他授权（如商业授权或 AGPL-3.0-only），替换 `LICENSE` 与各构建文件中的 license 声明即可。