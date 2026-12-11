# ThinkKit · dotnet-service

ThinkKit 的 .NET 后端（企业组织架构 / 权限 / 审计 / 公告 / 文件 / BI 报表 / AI 管理助手）。

- **后端**：.NET 11 + Minimal API（无 Controller）+ EF Core（SCD2 拉链版本化）
- **前端**：`../app`（Vue 3 + Vite + Element Plus + Pinia）
- **数据库**：默认 SQLite（`app_data/WebApi.db`），可切 PostgreSQL；新建业务表的**建表基线为 `sql/V*__create_*.sql`（手工执行）**，EF `EnsureCreated` 仅用于本地空库快速起库
- **权限**：端点级功能权限码（`Shared/Authorization`），启动期 fail-closed 审计

## 快速开始

```powershell
dotnet build ThinkKit.slnx
dotnet run --project src/Presentation/WebApi
```

默认账号：`admin / 123456`。接口前缀 `/api`，Swagger 在开发环境启用。

> 新增业务表：生成 `dotnet-service/sql/V*__create_*.sql` 并**手工执行**；EF `EnsureCreated` 只用于本地空库起库。

前端见 `../app`（`npm install; npm run dev`）。

## 目录

```
src/
├── Domain/          实体、值对象、领域接口
├── Application/     用例编排、DTO、校验（Mediator）
├── Infrastructure/  EF Core、认证、存储、权限、AI 持久化
├── Shared/          MemoryGuard、授权（权限码/策略）、Office 工具
└── Presentation/WebApi/  Minimal API + 种子数据 + AI 通道工厂
tests/
├── UnitTest/        xUnit v3（直接运行 UnitTest.exe，MTP runner 下 dotnet test 可能显示 0）
└── e2e/             Node 脚本（smoke / ai / provider / memory / session / time）
```

## 关键约定

1. **端点只用 Minimal API**，不再新增 Controller。
2. **每个端点必须显式声明访问规则**（`RequirePermission` / `AllowAnyAuthenticated` / `AdminOnly` / `SelfOrPermission`），启动期缺声明会直接失败。
3. **SCD2 写侧**必须「关旧 + 开新」，漏掉关旧会导致当前版本查询多行。
4. **不写反射式代码**（按名反射、`Activator.CreateInstance(Type)`、`MakeGenericType`）。
5. **AI 密钥不入库**：只放 `appsettings.Local.json`（构建期复制、发布产物排除）或环境变量；运行时通道配置在 `sys_ai_provider` 表。

## AI 助手

- 行为参数在 `appsettings.json` 的 `Ai` 节；模型通道（端点 / Key / 并发 / 权重）在「AI 模型配置」页维护。
- 未配置任何可用通道时，对话接口返回 503 并给出明确提示。
- 工具面固定为两个只读工具（`search_tools` + `query_aggregate`），启动期审计，新增能力需先改隔离方案。

## 同步来源

`dotnet-service` 持续从外部迭代工程同步，规则见 [`.agents/rules/sync-source.md`](../.agents/rules/sync-source.md)。
