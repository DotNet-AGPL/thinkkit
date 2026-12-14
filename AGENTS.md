# ThinkKit 项目说明

<!-- 加载项目规则 -->
@loadRule: .agents/rules/project-rules.md
@loadRule: .agents/rules/agent-conventions.md
@loadRule: .agents/rules/auto-subagent.md
@loadRule: .agents/rules/sync-source.md
@loadRule: .agents/rules/ai-tool-surface.md

## 项目概述

ThinkKit 是一个企业级全栈 Web 应用：一套 Vue 3 前端 + 两套平行后端（.NET 11 / Java 21）。两套后端实现同一套 API 契约、功能对等，部署时由使用者**任选其一**。

- **前端**：Vue 3 + TypeScript + Vite + Element Plus + Pinia
- **后端 A（.NET，对齐基准）**：.NET 11 + ASP.NET Core Minimal API + EF Core
- **后端 B（Java）**：Spring Boot 3 + Java 21 + MyBatis-Plus + MyBatis-Plus-Join
- **数据库**：SQLite 3（默认，单机文件库）；.NET 可选 PostgreSQL
- **认证**：JWT（.NET：ASP.NET Identity；Java：Spring Security + Token 黑名单）
- **BI 报表**：自定义报表配置与数据导出（双端）
- **接口文档**：.NET 内置 OpenAPI；Java SpringDoc OpenAPI (Swagger)
- **监控 / 缓存（Java 侧）**：Spring Boot Actuator / Spring Cache + Caffeine

## 项目结构

```
thinkkit/
├── vue-app/                # 前端应用 (Vue 3 + TS + Vite)
│   ├── src/
│   │   ├── api/            # 接口封装（与 types/、views/ 同构按模块分组）
│   │   │   ├── ai/         # assistant / ops / provider
│   │   │   ├── file/       # businessFileManage / personalFileManage
│   │   │   ├── notice/     # noticePortal
│   │   │   └── sysModule/  # auth / sysUser / role / roleMenu / menu / department /
│   │   │                   # post / permission / entityMeta / operationLog /
│   │   │                   # operationConfig / loginHistory / onlineUser /
│   │   │                   # noticeManage / biReport / systemInfo / file
│   │   ├── assets/         # 静态资源
│   │   ├── components/     # GeneralFileUpload / ImageUpload / IconSelector
│   │   │   └── layout/     # AppHeader / AppSidebar / DashboardLayout / RecursiveMenu
│   │   ├── composables/    # useAppConfig / useMenuData / useMenuManage / useMenuMetaMap /
│   │   │                   # usePermission / useIconMap / useResponsive / useUserTabs
│   │   ├── config/         # appConfig：defaults.ts / index.ts / types.ts
│   │   ├── directives/     # v-auth 权限指令（auth.ts / index.ts）
│   │   ├── router/         # index.ts + modules/{login,file,ai}.ts + modules/sysModule/*.ts
│   │   ├── stores/         # Pinia（permission.ts）
│   │   ├── styles/         # 全局样式 (SCSS)
│   │   ├── types/          # TS 类型（与 api/ 同构）
│   │   ├── utils/          # request / auth / markdown / url
│   │   ├── views/
│   │   │   ├── ai/         # AiAssistant / AiOps / AiProvider
│   │   │   ├── file/       # BusinessFileManage / PersonalFileManage
│   │   │   ├── home/       # Home + components/{HomeHero,NoticeBoard,NoticeAllDialog,SystemInfoCard,LoginInfoCard}
│   │   │   ├── sysModule/  # audit/ bi_report/ common/ config/ menu/ monitor/
│   │   │   │               # notice/ system/
│   │   │   ├── Home.vue / Login.vue / 403.vue / 404.vue
│   │   ├── App.vue         # 根组件
│   │   ├── bootstrap.ts    # 装配 Pinia / 路由 / ElementPlus / 图标 / 指令
│   │   └── main.ts         # 入口（仅 mount）
│   ├── package.json
│   ├── vite.config.ts      # base：dev=/static/、prod=./；dev 代理 /api、/files → :5000
│   └── .env.development / .env.production
│
├── dotnet-service/         # 后端服务 (.NET 11，双后端对齐基准)
│   ├── src/{Domain,Application,Infrastructure,Shared,Presentation}
│   ├── tests/UnitTest/
│   └── docs/guides/        # riok-mapperly-usage.md
│
├── java-service/           # 后端服务 (Spring Boot 3 + Java 21)
│   ├── src/main/java/com/thinkkit/
│   │   ├── ThinkKitApplication.java
│   │   ├── sysModule/      # DDD-lite：domain / application / controller / dto / vo / infrastructure{mapper,persistence}
│   │   │   ├── sysAi/      # AI 助手（对话 / SSE / 通道池 / 工具聚合）
│   │   │   ├── sysAuth/ sysBiReport/
│   │   │   ├── sysFile/ sysBusinessFile/ sysPersonalFile/
│   │   │   ├── sysDept/ sysPost/ sysUser/ sysRelation/
│   │   │   ├── sysMenu/ sysRole/ sysPermission/
│   │   │   └── sysNotice/ sysOperation/ sysSystemInfo/
│   │   ├── common/         # Result / BaseEntity / Copyable / Paged / enums /
│   │   │   │               # repository（BaseRepository+Impl）/ scd2（Scd2Template）/ storage
│   │   │   └── controller/ # PublicController / SystemController
│   │   ├── config/         # Security / WebMvc / ApiPathRewriteFilter / AppConfigInjectFilter /
│   │   │                   # MyBatis / SqliteEnvironmentPostProcessor / Jackson / Cache
│   │   ├── security/       # JWT 过滤器与 Token 提供者
│   │   ├── datasource/     # 动态数据源与异步透传
│   │   ├── exception/      # BusinessException / 全局异常处理
│   │   └── util/           # 工具类（含 SQL 解析）
│   ├── src/main/resources/
│   │   ├── application.yml / application-{dev,prod,test}.yml
│   │   ├── db/init.sql     # 系统表初始化（系统表 + 种子 + AI 三表 + 菜单）
│   │   └── logback-spring.xml
│   ├── wwwroot/static/     # 运行时前端托管目录（gitignore，打包/发布时写入）
│   ├── docs/guides/        # mapstruct-usage.md
│   └── pom.xml             # Maven（langchain4j-open-ai / mapstruct / lombok）
│
├── miniprogram/            # 微信小程序（一个子目录 = 一个独立小程序）
│   └── account/            # 账号助手（独立客户端；对应后端绑定/扫码登录接口已下线）
│       ├── app.js / app.json / app.wxss / project.config.json / sitemap.json
│       ├── api/ components/ config/ docs/
│       ├── pages/          # index / mine / login / bind / loginHistory
│       └── utils/
│
├── docs/                   # 架构文档 + 实体模型
└── build-{java-vue,dotnet-vue,all}.{bat,sh}   # 打包脚本
```

## 构建和运行

```bash
# 前端（dev server，/api 与 /files 默认代理到 .NET :5000）
cd vue-app && npm install && npm run dev    # http://localhost:5173/static/

# 后端（二选一；SQLite，首次启动自动建库 + 灌 admin/123456）

# .NET（前端 dev 的默认代理目标）
cd dotnet-service && dotnet run --project src/Presentation/WebApi --urls http://localhost:5000

# Java（:8080；本地联调时把 vue-app/vite.config.ts 的 proxy target 改成 http://localhost:8080）
cd java-service && mvn spring-boot:run       # http://localhost:8080/api

# 前端托管：Java 端从 ${user.dir}/wwwroot/static 读取（/static 与 /static/ 返回注入后的入口页）
#   或先把 dist 拷到 java-service/wwwroot/static

# API 文档
#   .NET: http://localhost:5000/openapi/v1.json
#   Java: http://localhost:8080/swagger-ui.html（context-path=/api 时为 /api/swagger-ui.html）
```

### 打包脚本（仓库根目录，`.bat` / `.sh` 同名）

| 脚本 | 产物 | 说明 |
|------|------|------|
| `build-dotnet-vue` | `deploy_out_dotnet/WebApi/` | win-x64 自包含 exe + `wwwroot/static/`（保留 `wwwroot/files`） |
| `build-java-vue` | `deploy_out_java/` | jar + `wwwroot/static/` |
| `build-all` | `deploy_out_all/{java,dotnet}/` | 前端只构建一次，再分别调上面两个脚本 `--no-vue` |

- 两套后端产物结构已对齐：都是 `wwwroot/static`（Java 从 `user.dir` 解析，必须在产物根目录启动）
- 通用参数 `--no-vue` 复用已有 `vue-app/dist`；`.NET` 脚本额外支持 `--rid <rid>`（默认 `win-x64`）
- 三个 `deploy_out_*` 目录均已 gitignore
- 依赖：Java 脚本需 **JDK 21+** 与 `mvn`，.NET 脚本需 `dotnet`，前端需 `npm`

## 数据库

> 两端默认库：.NET 使用 SQLite（默认 `app_data/WebApi.db`，EF `EnsureCreated` 建表）或 PostgreSQL（`Database:Provider` 切换）；Java 使用 SQLite（`java-service/data/thinkkit.db`，启动执行 `db/init.sql`）。以下细节以 Java 端为例。

- **SQLite 单机部署**：数据文件 `java-service/data/thinkkit.db`（已 gitignore），首次启动自动执行 `db/init.sql` 建**系统表 + 种子**（含完整菜单）
- **PostgreSQL（两端可选）**：
  - .NET：`Database:Provider=Postgres` + `ConnectionStrings:Postgres`，EF `EnsureCreated` 建表；部分唯一索引过滤器按 provider 生成（SQLite `deleted = 0` / PG `deleted = FALSE`，见 `AppDbContext.OnModelCreating` 末尾）
  - Java：`--spring.profiles.active=pg`（见 `application-pg.yml`，`APP_PG_URL` / `APP_PG_USERNAME` / `APP_PG_PASSWORD`），首次启动执行 `db/init-pg.sql`；时间列 `TIMESTAMP`、布尔列 `INTEGER`（0/1，配 `BooleanIntTypeHandler`），分页方言随 `database.provider` 切换
  - 数据管理模块（Java）目前仅支持 SQLite，PG 环境会返回明确错误
- **重置数据库**：删除 `java-service/data/thinkkit.db*` 后重启（重建系统表），再按顺序手工执行 `java-service/sql/V*.sql` 补业务表
- **路径覆盖**：环境变量 `APP_SQLITE_PATH`（生产建议设为 `/app/data/thinkkit.db` 并挂载持久卷）
- **SQL 基线**：
  - 系统表 + 种子：`java-service/src/main/resources/db/init.sql`（启动自动执行，不再追加业务表）
  - 新建业务模块：`java-service/sql/V{version}__create_{module}_tables.sql`（版本递增，**手工执行**）
- **限制**：SQLite 单写，仅适合单实例；不支持多实例/高并发写入

**API 服务**：Java `http://localhost:8080/api` ／ .NET `http://localhost:5000/api`

**API 文档**：Java `http://localhost:8080/swagger-ui.html`（`context-path=/api` 时为 `/api/swagger-ui.html`）；.NET `http://localhost:5000/openapi/v1.json`

**Actuator 端点（Java）**：http://localhost:8080/api/actuator

## 核心功能

> 以下按 Java 端实现描述；.NET 端功能对齐（JWT + ASP.NET Identity、EF Core），文件组织不同。

### 1. 认证与授权

- **JWT 认证**：无状态 Token 认证，支持 Bearer 格式
- **Spring Security**：权限控制和安全防护
- **密码加密**：BCrypt 加密存储
- **白名单机制**：支持配置免认证路径
- **Token 黑名单**：支持强制下线功能
- **登录方式**：账号密码登录（JWT）

### 2. RBAC 权限系统

- **角色管理**：创建、编辑、删除角色
- **角色成员**：通过 `sys_role_member` 统一维护用户 / 部门 / 岗位三类成员（`member_type` 区分 USER/DEPARTMENT/POST）
- **角色菜单**：为角色分配菜单权限
- **用户角色**：一个用户可分配多个角色；角色可挂多个用户/部门/岗位

### 3. 组织架构

- **部门管理**：支持多级部门结构（树形）
- **主组织**：标识公司主组织
- **用户部门**：支持一个用户任职多个部门
- **岗位管理**：记录用户在不同部门的岗位信息

### 4. 菜单管理

- **多级菜单**：支持目录、菜单、按钮三级
- **路由配置**：前端组件路径映射
- **权限标识**：细粒度权限控制
- **图标支持**：集成 Element Plus 图标

### 5. 登录历史与操作日志

记录用户每次登录的详细信息：
- 登录时间、IP、地点
- 浏览器、操作系统、设备类型
- 登录状态（成功/失败）
- Token 标识

操作日志记录：
- 用户操作行为审计
- 操作时间、操作人、操作类型
- 请求参数、响应结果
- **日志备份**：支持定时任务自动备份历史日志

### 6. 实体元数据与操作配置

- **实体元数据**：管理数据库实体表的元信息、字段配置
- **操作配置**：配置表格的操作行为、拦截规则
- **数据拦截**：支持启用/禁用数据拦截功能
- **表结构同步**：自动同步数据库表结构

### 7. BI 报表模块

自定义 BI 报表配置与数据查询系统：

- **报表管理**：创建、编辑、删除、复制报表
- **可视化配置**：通过界面配置查询字段、关联表、筛选条件
- **报表执行**：执行报表查询并展示结果
- **数据导出**：支持 Excel、CSV、PDF 格式导出
- **查询缓存**：支持报表结果缓存
- **权限控制**：报表访问权限与导出权限
- **查询历史**：记录用户查询和导出历史
- **多表关联**：支持 LEFT/RIGHT/INNER/FULL JOIN 和 UNION ALL

### 8. 动态数据源

支持运行时动态切换数据库：

- **多数据源配置**：基于 dynamic-datasource-spring-boot-starter
- **@DS 注解**：方法级别数据源切换
- **线程池支持**：DataSourceTaskDecorator 保证异步任务数据源正确传递

### 9. AI 助手（对齐 dotnet-service）

Java `java-service/` 已复刻 .NET 的 AI 助手模块，前端 `vue-app` 三个页面（`views/ai/AiAssistant` / `AiOps` / `AiProvider`）可直接对接：

- **包路径**：`com.thinkkit.sysModule.sysAi`（domain / application / infrastructure / controller / dto / vo）
- **三张表**：`sys_ai_provider`（通道配置）、`sys_ai_conversation`（会话标题/置顶/上下文记忆）、`sys_ai_chat`（对话记录，只插入）
- **通道池**：按通道并发上限调度（`Semaphore`），会话粘性 + 命中权重加权随机；429 冷却、401/403 进程内失效、5xx 退避换通道（最多切换 2 次；流式仅在首字前切换）
- **工具面固定 2 个**：`search_tools`（检索 7 个只读聚合）、`query_aggregate`（执行查询，支持 scope/filters/groupBy/metrics）；工具调用上限 6 次、同一聚合 3 次；兼容标准 tool_calls 与 DSML 文本调用
- **流式**：`POST /ai/chat/stream` 返回 `SseEmitter`，事件 `session / queued / step / delta / done / error`
- **客户端库**：LangChain4j `langchain4j-open-ai`（OpenAI 兼容），按通道动态注入 `session_header` 与 `extra_headers`
- **配置**：`ai.*`（`enabled` 默认 false，dev 环境为 true；超时 / 工具上限 / 行数上限 / 历史裁剪）；Key 只存 `sys_ai_provider.api_key`
- **授权**：手工校验 `ai:assistant` / `ai:ops` / `ai:provider`（管理员放行），菜单编码 `AI_CENTER / AI_ASSISTANT / AI_OPS / AI_PROVIDER`
- **停止生成**：前端点「停止」会先调 `POST /ai/chat/cancel` 再断开（同步 Servlet 写 SSE 无法可靠感知断开，故不像 .NET 那样只依赖断连）
- **建表脚本**：系统表在 `java-service/src/main/resources/db/init.sql`（含 AI 三表与菜单）；新业务表走 `java-service/sql/V*.sql`（手工执行）
- **与 .NET 的已知差异**：`scope=all/asOf` 返回全部历史版本但**不含已逻辑删除**的记录（Java 用 MyBatis-Plus 逻辑删除，未为 AI 单独开旁路）

### 10. 单据审批（BillStatus）

需要审批的单据（报销 / 合同 / 采购 / 变更单…）共用一套审批生命周期，与业务状态并存：

- **枚举**：`DRAFT` 待提交 → `IN_APPROVAL` 审批中 → `ARCHIVED` 已归档（生效，终态）；`CLOSED` 已关闭（永不生效，终态）
- **字段**：`billStatus` / 列 `bill_status TEXT NOT NULL DEFAULT 'DRAFT'` + `ix_{table}_bill_status`；实体**继承 `BillEntity`**（不要重复声明字段），.NET 列映射由 `AppDbContext` 统一处理
- **流转白名单**：`DRAFT→IN_APPROVAL/CLOSED`、`IN_APPROVAL→ARCHIVED/DRAFT/CLOSED`；`ARCHIVED`/`CLOSED` 终态不可流转
- **硬约定**：有效性只认 `ARCHIVED`；关联引用只允许选 `ARCHIVED`；只有 `DRAFT` 可编辑
- **代码资产**：`common/enums/BillStatusEnum`（Java）、`Domain/Common/Enums/BillStatusEnum`（.NET）、`types/common/billStatus.ts` + `components/BillStatusTag.vue`（前端）
- **规范**：[单据审批规范](./docs/单据审批规范.md)
- **未实现**：审批记录表与 `ApprovalService`（有单据接入时再上）

### 11. 数据管理（表浏览 + SQL 操作台）

系统管理下的轻量 DBeaver（Java / .NET 双端已实现）：

- **页面**：系统管理 → 数据管理（`sys/DataManage`）；两个页签：表浏览 / SQL 操作台
- **后端模块**：`Domain/Data` · `Application/Data` · `Infrastructure/Persistence/Repositories/Data` · `Endpoints/Data`（.NET）；`sysModule/sysData`（Java）
- **权限码**：`sys:data`（浏览/查询）、`sys:data:write`（写操作，按钮级菜单 `SYS_DATA_WRITE`）
- **固定策略（无配置开关）**：单语句、DDL 拒绝、UPDATE/DELETE 必带 WHERE、写前自动备份（保留 10 份）、30s 超时、查询上限 1000 行、每次执行落 `sys_data_query_log`
- **敏感列**：`password* / api_key / secret / token / securitystamp`（忽略大小写与下划线）显示为 `******`
- **拉链表**：默认只看 `valid_to IS NULL`，可切"含历史版本"；直接写绕过「关旧开新」，前端警告 + 后端记日志
- **数据库支持**：.NET 支持 SQLite 与 PostgreSQL（按 `Database:Provider` 分派自省/备份：SQLite 走 `sqlite_master`+`PRAGMA`+`VACUUM INTO`；PG 走 `information_schema`+`pg_catalog`+ 目标表快照到 `data_admin_backup` schema）；Java 端目前仅 SQLite
- **升级策略**：不保留老库迁移（无 Migrations、无幂等补表/补菜单）；结构或种子变更后删除库文件重启重建
- **文档**：[数据管理](./docs/数据管理.md)

## API 端点

### 认证相关

| 方法 | 端点 | 描述 | 认证 |
|------|------|------|------|
| POST | /api/auth/login | 用户登录 | 否 |
| POST | /api/auth/register | 用户注册 | 否 |
| GET | /api/user/me | 获取当前用户 | 是 |
| PUT | /api/user/me/password | 修改密码 | 是 |

### 用户管理

| 方法 | 端点 | 描述 |
|------|------|------|
| GET | /api/user | 查询用户列表 |
| GET | /api/user/{id} | 获取用户详情 |
| POST | /api/user | 创建用户 |
| PUT | /api/user/{id} | 更新用户 |
| DELETE | /api/user/{id} | 删除用户 |

### 组织架构

| 方法 | 端点 | 描述 |
|------|------|------|
| GET | /api/department/tree | 获取部门树 |
| POST | /api/department | 创建部门 |
| PUT | /api/department/{id} | 更新部门 |
| DELETE | /api/department/{id} | 删除部门 |

### 岗位管理

| 方法 | 端点 | 描述 |
|------|------|------|
| GET | /api/post | 获取岗位列表 |
| POST | /api/post | 创建岗位 |
| PUT | /api/post/{id} | 更新岗位 |
| DELETE | /api/post/{id} | 删除岗位 |

### 权限管理

| 方法 | 端点 | 描述 |
|------|------|------|
| GET | /api/role | 获取角色列表 |
| POST | /api/role | 创建角色 |
| POST | /api/role/{id}/users | 分配用户 |
| POST | /api/role/{id}/menus | 分配菜单 |
| POST | /api/role/{id}/departments | 分配部门 |
| POST | /api/role/{id}/posts | 分配岗位 |

### 菜单管理

| 方法 | 端点 | 描述 |
|------|------|------|
| GET | /api/menu/tree | 获取菜单树 |
| POST | /api/menu | 创建菜单 |
| PUT | /api/menu/{id} | 更新菜单 |
| DELETE | /api/menu/{id} | 删除菜单 |

### 登录历史与操作日志

| 方法 | 端点 | 描述 | 认证 |
|------|------|------|------|
| GET | /api/login-history | 登录历史列表 | 是 |
| GET | /api/login-history/{id} | 登录历史详情 | 是 |
| GET | /api/operation-log | 操作日志列表 | 是 |
| GET | /api/operation-log/{id} | 操作日志详情 | 是 |

### 在线用户

| 方法 | 端点 | 描述 | 认证 |
|------|------|------|------|
| GET | /api/online-user | 在线用户列表 | 是 |
| DELETE | /api/online-user/{token} | 强制下线 | 是 |

### 实体元数据

| 方法 | 端点 | 描述 | 认证 |
|------|------|------|------|
| GET | /api/entity-meta | 实体元数据列表 | 是 |
| GET | /api/entity-meta/{id} | 实体元数据详情 | 是 |
| POST | /api/entity-meta | 创建实体元数据 | 是 |
| PUT | /api/entity-meta/{id} | 更新实体元数据 | 是 |
| DELETE | /api/entity-meta/{id} | 删除实体元数据 | 是 |

### 操作配置

| 方法 | 端点 | 描述 | 认证 |
|------|------|------|------|
| GET | /api/operation-config | 操作配置列表 | 是 |
| GET | /api/operation-config/{id} | 操作配置详情 | 是 |
| POST | /api/operation-config | 创建操作配置 | 是 |
| PUT | /api/operation-config/{id} | 更新操作配置 | 是 |
| DELETE | /api/operation-config/{id} | 删除操作配置 | 是 |

### 数据管理（Java / .NET）

| 方法 | 端点 | 描述 | 权限 |
|------|------|------|------|
| GET | /api/data/tables | 表列表 | sys:data |
| GET | /api/data/tables/{tableName} | 表详情（列 / 索引 / DDL） | sys:data |
| GET | /api/data/tables/{tableName}/rows | 分页行数据 | sys:data |
| POST | /api/data/query | 执行查询（仅 SELECT / WITH） | sys:data |
| POST | /api/data/execute | 执行增删改（需 confirm） | sys:data:write |
| GET | /api/data/history | 执行历史 | sys:data |

### 文件管理

| 方法 | 端点 | 描述 | 认证 |
|------|------|------|------|
| POST | /api/file/upload | 上传文件 | 是 |
| GET | /api/file/{id} | 获取文件 | 是 |
| DELETE | /api/file/{id} | 删除文件 | 是 |

### BI 报表

| 方法 | 端点 | 描述 | 认证 |
|------|------|------|------|
| GET | /api/bi-report | 分页查询报表 | 是 |
| GET | /api/bi-report/enabled | 获取所有启用报表 | 是 |
| GET | /api/bi-report/authorized | 获取用户授权报表 | 是 |
| GET | /api/bi-report/code/{reportCode} | 按编码获取报表 | 是 |
| GET | /api/bi-report/{id} | 获取报表详情 | 是 |
| POST | /api/bi-report | 创建报表 | 是 |
| PUT | /api/bi-report/{id} | 更新报表 | 是 |
| DELETE | /api/bi-report/{id} | 删除报表 | 是 |
| POST | /api/bi-report/{id}/copy | 复制报表 | 是 |
| PUT | /api/bi-report/{id}/status | 切换报表状态 | 是 |
| GET | /api/bi-report/by-data-table/{dataTableId} | 按数据表获取报表 | 是 |
| POST | /api/bi-report/execute | 执行报表查询 | 是 |
| GET | /api/bi-report/{id}/columns | 获取报表列配置 | 是 |
| GET | /api/bi-report/{id}/statistics | 获取报表统计 | 是 |
| GET | /api/bi-report/query-history | 查询历史列表 | 是 |
| GET | /api/bi-report/recent | 最近查询报表 | 是 |
| POST | /api/bi-report/export | 导出报表数据 | 是 |

## 数据库表结构

> **系统表以 `java-service/src/main/resources/db/init.sql` 为准**（22 张表）；**新建业务模块表以 `java-service/sql/V*__create_*.sql` 为准**（手工执行）。本节与两者保持同步。

### 核心表 / 前缀

| 分类 | 表前缀 | 示例 |
|------|--------|------|
| 系统表 | `sys_` | sys_user, sys_role, sys_menus, sys_department |
| 业务表 | `biz_` / `personal_` | biz_file, personal_file（新业务表按需新增） |

### 认证与组织表

| 表名 | 描述 |
|------|------|
| sys_user | 用户表 |
| sys_department | 部门表（多级树、主组织标识） |
| sys_post | 岗位表 |
| sys_user_department | 用户部门关联表（支持一人多部门） |

### RBAC 权限表

| 表名 | 描述 |
|------|------|
| sys_role | 角色表 |
| sys_role_member | 角色成员关联表（`member_type`：USER/DEPARTMENT/POST） |
| sys_role_menu | 角色菜单关联表 |
| sys_menus | 菜单表（目录 / 菜单 / 按钮三级） |

### 日志与审计表

| 表名 | 描述 |
|------|------|
| sys_user_login_history | 登录历史表 |
| sys_operation_log | 操作日志表 |
| sys_operation_log_detail | 操作日志详情（字段级变更） |

### 配置表

| 表名 | 描述 |
|------|------|
| sys_entity_meta | 实体元数据 |
| sys_operation_config | 操作配置表 |
| sys_data_query_log | 数据管理执行日志（SQL 操作台审计，只增不改） |

### BI 报表表

| 表名 | 描述 |
|------|------|
| sys_bi_report | BI 报表配置表 |
| sys_bi_query_history | 查询历史记录表 |

### 文件与公告表

| 表名 | 描述 |
|------|------|
| sys_file | 系统文件表 |
| biz_file | 业务文件表 |
| personal_file | 个人文件表 |
| sys_notice | 系统公告表 |

### AI 助手表

| 表名 | 描述 |
|------|------|
| sys_ai_provider | 模型通道配置（Key / 端点 / 并发上限） |
| sys_ai_conversation | 会话（标题 / 置顶 / 上下文记忆） |
| sys_ai_chat | 对话记录（只插入） |

> 全部表均为 SCD2 拉链结构（`uid` / `valid_from` / `valid_to` + `deleted` 逻辑删除），更新走「关旧开新」。

## 技术栈版本

### 后端（.NET）

| 技术 | 版本 |
|------|------|
| .NET | 11（net11.0） |
| ASP.NET Core / OpenAPI | 11.0.0 |
| EF Core（SQLite / Npgsql） | 11.0.0 |
| ASP.NET Identity | 11.0.0 |
| Microsoft.Extensions.AI | 11.0.1 |
| Riok.Mapperly | 5.0.0-next.12 |
| AutoWire | 1.26.0 |
| PolyType | 1.4.1 |
| Isopoh.Cryptography.Argon2 | 2.0.0 |
| Serilog | 11.0.0 / 7.0.0 |

### 后端（Java）

| 技术 | 版本 |
|------|------|
| Java | 21（已启用虚拟线程） |
| Spring Boot | 3.5.12 |
| MyBatis-Plus | 3.5.16 |
| MyBatis-Plus-Join | 1.5.7 |
| MyBatis Spring Boot | 3.0.4 |
| Dynamic Datasource | 4.5.0 |
| SQLite JDBC | 3.54.1.0 |
| JJWT | 0.13.0 |
| SpringDoc OpenAPI | 2.8.16 |
| Spring Boot Actuator | 3.5.12 |
| Spring AOP | 3.5.12 |
| Spring Cache | 3.5.12 |
| Caffeine | 最新 |
| TransmittableThreadLocal | 2.14.5 |
| Apache POI | 5.2.5 |
| Hutool JSON | 5.8.30 |
| Lombok | 最新 |

### 前端

| 技术 | 版本 |
|------|------|
| Vue | 3.5.31 |
| TypeScript | 5.9.3 |
| Vite | 7.3.1 |
| Vue Router | 4.6.4 |
| Pinia | 3.0.4 |
| Element Plus | 2.13.6 |
| @element-plus/icons-vue | 2.3.2 |
| @vueuse/core | 14.2.1 |
| @vue-flow/core | ^1.48.2 |
| @vue-flow/background | ^1.3.2 |
| @vue-flow/controls | ^1.1.3 |
| @vue-flow/minimap | ^1.5.4 |
| xlsx | ^0.18.5 |
| Axios | 1.13.6 |
| Sass | 1.98.0 |

## 开发规范

### 前端
- Vue 3 Composition API + `<script setup>` + TypeScript 严格模式
- 组件命名 PascalCase，API 封装在 `api/`，类型定义在 `types/`
- 状态管理 Pinia，可复用逻辑封装为 Composable

### 后端（.NET）
- Minimal API（无 Controller），按模块 / 页面拆 `Endpoints`
- EF Core + SCD2 拉链（`Update(old)` + `Add(next)` 关旧开新）
- 对象映射用 Riok.Mapperly（源生成，AOT 友好），禁止反射式映射
- 统一返回 `Result<T>` 包装，JWT + ASP.NET Identity

### 后端（Java）
- Java 21 新特性（Record, Pattern Matching, Virtual Threads）
- Lombok 简化代码，MyBatis-Plus ORM
- RESTful API + 统一返回结果封装 `Result<T>`
- DTO 数据传输，VO 视图展示
- **对象映射统一用 MapStruct**（对齐 .NET Riok.Mapperly）：实体自带 `copy()`（`Copyable<T>`），VO 提供 `from()`，DTO 提供 `toEntity()` / `applyTo()`；版本化更新走 `old.copy()` → 改副本 → `scd2.update(old, next)`。禁止 `BeanUtils.copyProperties`。详见 `java-service/docs/guides/mapstruct-usage.md`

### 前后端类型对接规范

**核心原则：前端 TypeScript 类型定义必须与后端实体 / VO / DTO 保持一致（Java、.NET 双端同一契约）**

#### Java → TypeScript 类型映射

| Java 类型 | TypeScript 类型 | 说明 |
|-----------|-----------------|------|
| `Boolean` | `boolean` | Jackson 序列化为 `true/false`，不是 `0/1` |
| `Integer` | `number` | 普通整数 |
| `Long` | `number` | 大整数（注意精度边界） |
| `String` | `string` | 字符串 |
| `LocalDateTime` | `string` | JSON 序列化为 ISO 字符串 |
| `BigDecimal` | `number` | JSON 序列化为数字 |
| `List<T>` | `T[]` | 数组 |
| `Map<K,V>` | `Record<K, V>` | 对象 |
| 枚举类型 | `type` 或 `string` | 后端枚举通常序列化为名称字符串 |

#### Boolean 类型特别说明

**数据流转全链路**：

| 层级 | 类型 | 实际值 |
|------|------|--------|
| 数据库 | `tinyint(1)` | `0` / `1` |
| Java Entity | `Boolean` | `false` / `true` (MyBatis 自动转换) |
| JSON 序列化 | Jackson | `"true"` / `"false"` (不是 `0/1`) |
| 前端接收 | TS `boolean` | `true` / `false` |

**常见错误示例**：

```typescript
// ❌ 错误：看到数据库存 0/1，前端就用 number
interface User {
  isAttendance: number  // 错误！
}

// ❌ 错误：赋值时用数字
formData.isAttendance = 1  // TypeScript 报错：Type 'number' is not assignable to type 'boolean'

// ✓ 正确：与后端 Boolean 类型一致
interface User {
  isAttendance: boolean  // 正确
}

// ✓ 正确：赋值用真正的布尔值
formData.isAttendance = true   // 正确
formData.isAttendance = false  // 正确
```

**后端示例**：

```java
// Entity 定义
@Entity
public class User {
    private Boolean isAttendance;  // Java Boolean
}

// JSON 响应（Jackson 序列化）
{ "isAttendance": true }  // ← 是 true/false，不是 1/0
```

#### 枚举类型对接

**Java 枚举通常序列化为字符串名称**：

```java
// 后端枚举定义
public enum UserStatus {
    DISABLED,  // 0
    ENABLED    // 1
}

// Entity
private UserStatus status;

// JSON 响应
{ "status": "ENABLED" }  // ← 序列化为枚举名称，不是数字
```

**前端对接方式**：

```typescript
// 方式1：使用类型字面量（推荐）
type UserStatus = 'DISABLED' | 'ENABLED'

interface User {
  status: UserStatus
}

// 方式2：如果后端配置了序列化为数字
type UserStatus = 0 | 1

interface User {
  status: UserStatus
}

// 注意：必须查看后端枚举的 @JsonValue 配置
```

#### 开发流程规范

**新增接口时**：

1. **查看后端 VO/DTO 定义**：
   - 打开对应的 `vo/` 或 `dto/` 目录
   - 确认每个字段的确切类型
   
2. **创建前端类型文件**：
   - 在 `vue-app/src/types/` 创建对应接口
   - 类型必须与后端完全一致

3. **赋值时使用正确类型**：
   - Boolean 用 `true/false`
   - 枚举用字符串或定义的 type

**类型冲突时的解决原则**：

| 场景 | 解决方案 |
|------|----------|
| 前端类型与后端不一致 | **以实体定义为准**，前端修改类型 |
| 不确定后端类型 | 查看源码，不要猜测 |
| 后端返回类型有变化 | 同步更新前端类型定义 |

#### 实际案例参考

**已修复的类型错误**（本次修复记录）：

| 后端 Entity | 前端原错误 | 正确修改 |
|-------------|------------|----------|
| `User.isAttendance: Boolean` | `isAttendance: number` | `isAttendance: boolean` |
| `UserDepartment.isMain: Boolean` | `isMain: number` | `isMain: boolean` |
| `Department.isMasterOrg: Boolean` | `isMasterOrg: number` | `isMasterOrg: boolean` |

**修复前后对比**：

```typescript
// ❌ 修复前（错误）
formData.isAttendance = 1        // Type 'number' is not assignable to type 'boolean'
dept.isMain = index === 0 ? 1 : 0  // 同上

// ✓ 修复后（正确）
formData.isAttendance = true
dept.isMain = index === 0  // boolean 类型
```

### 命名规范

| 类型 | 规范 | 示例 |
|------|------|------|
| 方法名 | camelCase，纯 ASCII | `getUserInfo`, `convertNodeTypeToFrontend` |
| 类名 | PascalCase | `UserService`, `MenuController` |
| 常量 | SCREAMING_SNAKE_CASE | `MAX_RETRY_COUNT` |
| 包名 | 全小写，点分隔 | `com.thinkkit.menu.service` |

### 缓存使用规范

**项目提供两种缓存方案，根据场景选择使用：**

#### 1. MemoryCacheUtil（自定义内存缓存）

**适用场景：**
- 数据行权限拦截器（行权限、列权限、表配置）
- 操作日志拦截配置缓存
- 高频查询、低频变更的数据
- 需要按类分区管理的缓存

**使用方式：**
```java
import com.thinkkit.util.MemoryCacheUtil;

// 读取缓存
var clazz = this.getClass();
var method = "getByTableName";
var params = new LinkedHashMap<String, Object>();
params.put("tableName", tableName);

var cacheValue = MemoryCacheUtil.GetCache(clazz, method, params);
if ((cacheValue != null && cacheValue.getValue() != null)) {
    return (YourType) cacheValue.getValue();
}

// 查询数据库并写入缓存
var result = yourMapper.selectByTableName(tableName);
MemoryCacheUtil.SetCache(clazz, method, params, result, 60); // 60秒过期
return result;
```

**特性：**
- 过期时间：手动设置（通常 60 秒）
- 清理策略：后台线程每 10 秒自动清理过期缓存
- 分区管理：按类名分区，支持 `FreePartition()` 按类清除
- 线程安全：使用 `ConcurrentHashMap` 实现

**已使用位置：**
- `SqlInterceptor.getInterceptConfigFromCache()` - 操作拦截配置缓存

#### 2. Spring Cache + Caffeine

**适用场景：**
- 业务数据缓存（用户角色、菜单权限等）
- 需要 `@Cacheable` / `@CacheEvict` 注解驱动的场景
- 需要配置过期时间和最大权重的场景

**配置说明：**
```yaml
spring:
  cache:
    expire-seconds: 60
    maximum-weight: 104857600
```

### 安全规范

- 所有 API（白名单除外）需要 JWT Token
- Token 格式：`Bearer <token>`
- 密码使用 BCrypt 加密存储
- CORS 已配置允许跨域
- JWT 白名单在 `application.yml` 中配置

## 配置文件说明

### 后端配置 (application.yml)

```yaml
# 环境激活
spring.profiles.active: dev

# JWT 配置
jwt:
  secret: your-secret-key
  expiration: 86400000  # 24小时
  whitelist:
    - /auth/**
    - /public/**
    - /swagger-ui/**

# 动态数据源配置
spring:
  datasource:
    dynamic:
      primary: master
      strict: false
      datasource:
        master:
          url: jdbc:sqlite:${APP_SQLITE_PATH:./data/thinkkit.db}?journal_mode=WAL&busy_timeout=15000
          driver-class-name: org.sqlite.JDBC
```

### 前端配置 (vite.config.ts)

```typescript
server: {
  port: 5173,
  proxy: {
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true
    }
  }
}
```

### 前端环境变量 (.env.development)

```bash
# API 基础地址
VITE_API_BASE_URL=/api

# 应用标题
VITE_APP_TITLE=ThinkKit - 开发环境
```

## 注意事项

1. **数据库**：SQLite 文件由应用自动创建；重置时删除 `java-service/data/thinkkit.db*`
2. **JWT 密钥**：生产环境必须更换为安全的随机字符串
3. **环境变量**：生产环境敏感配置应使用环境变量
4. **日志级别**：生产环境通过 `application-prod.yml` 的 `logging.level` 覆盖为 ERROR，只输出错误日志
5. **CORS**：生产环境配置具体的允许域名，不要使用 `*`
6. **动态数据源**：异步任务需使用 `DataSourceTaskDecorator` 保证数据源正确传递

## 常见问题

### 1. 前端代理不生效
检查 `vite.config.ts` 中的 proxy 配置，确保后端服务运行在配置的 target 地址

### 2. JWT 认证失败
- 检查请求头是否包含 `Authorization: Bearer <token>`
- 检查 Token 是否过期
- 检查路径是否在白名单中

### 3. 数据库连接失败
- 检查 `APP_SQLITE_PATH` 指向的目录是否可写
- 检查文件是否被杀毒/同步工具占用（SQLite 单写）
- 删除损坏的 `thinkkit.db*` 后重启可重建

### 4. 日志文件位置
- 后端日志位于 `./logs/**` 目录
- DEBUG 日志: `logs/debug/log-debug-YYYY-MM-DD.*.log`
- INFO 日志: `logs/info/log-info-YYYY-MM-DD.*.log`
- ERROR 日志: `logs/error/log-error-YYYY-MM-DD.*.log`

### 5. BI 报表查询失败
- 检查报表 SQL 语法是否正确
- 检查数据表是否存在
- 查看后端日志获取具体错误信息
- 检查查询超时配置（`queryTimeout`）

### 6. 报表导出失败
- 检查导出格式是否在 `exportFormats` 中配置
- 检查导出行数是否超过 `exportMaxRows` 限制
- 检查用户是否有导出权限

## 文档

- [权限校验执行顺序](./docs/权限校验执行顺序.md)
- [实体模型设计](./docs/实体模型设计.md)
- [单据审批规范](./docs/单据审批规范.md)
- [MapStruct 使用指南（java-service）](./java-service/docs/guides/mapstruct-usage.md)
- [Mapperly 使用指南（dotnet-service）](./dotnet-service/docs/guides/riok-mapperly-usage.md)

## SQL 脚本

- **系统表 + 种子**：`java-service/src/main/resources/db/init.sql`（SQLite 方言，启动时自动执行；不再追加新业务表 DDL）
- **新建业务模块**：`java-service/sql/V{version}__create_{module}_tables.sql`（版本递增、幂等，**必须手工执行**）
- 开发库重置 = 删除 `java-service/data/thinkkit.db*` 后重启（重建系统表），再按顺序执行 `java-service/sql/V*.sql`
- 暂不引入 Flyway；结构变更一律落成新的 V* 脚本，不临时手改

## Agent 注意事项

1. 生成和执行 shell 命令的时候，使用 **pwsh** 替代 **powershell**
   例如，执行命令 **pwsh -Command** 而不是 **powershell -Command**

## .NET 后端（dotnet-service）

除 Java 版 `java-service/` 外，仓库另有一套 .NET 11 后端 `dotnet-service/`（Minimal API + EF Core + SCD2），前端共用 `vue-app/`：

- **入口**：`dotnet-service/src/Presentation/WebApi`（`dotnet run --project src/Presentation/WebApi`）
- **分层**：`Domain` / `Application` / `Infrastructure` / `Shared` / `Presentation`
- **库**：SQLite（`app_data/WebApi.db`），可选 PostgreSQL；**建表基线为 `dotnet-service/sql/V*__create_*.sql`（手工执行）**，EF `EnsureCreated` 仅用于本地空库快速起库
- **授权**：端点级功能权限码（`Shared/Authorization`），启动期 **fail-closed 审计**——每个 `/api` 端点必须声明访问规则
- **AI 助手**：`Application/Ai`（只读聚合查询 + 模型通道池）；密钥只进 `appsettings.Local.json` 或 `sys_ai_provider` 表
- **测试**：`dotnet-service/tests/UnitTest`（直接运行 `UnitTest.exe`，MTP 下 `dotnet test` 可能显示 0）
- **持续更新源**：`E:\Z_F_Data\Bobmao\会议系统-论坛\ForumConferenceClient`，同步规则见 `.agents/rules/sync-source.md`

## 技能触发规则

当用户输入包含以下模式时，自动调用对应技能：

| 用户输入模式 | 调用技能 |
|-------------|----------|
| `*创建管理页*` 或 `*实体生成管理页*` | `thinkkit-create-default-page` / `thinkkit-create-default-page-net` |
| `*同步一下*` / `*同步持续更新项目*` | 按 `.agents/rules/sync-source.md` 执行（不调用技能） |

- 匹配规则：输入包含"创建管理页"或"实体生成管理页"（如"使用User实体生成管理页"、"创建用户管理页"）
- 触发动作：自动加载 `thinkkit-create-default-page-net` skill 并执行（面向 dotnet-service/.NET 后端；Java 版 `thinkkit-create-default-page` 用于 `java-service/`）

---
