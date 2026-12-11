---
description: 持续更新源同步规则 - 源工程路径、排除清单、改名映射与验证步骤
alwaysApply: true
---

## 持续更新源同步规则

`dotnet-service` 与 `vue-app` 来自同一个持续迭代的外部工程，本仓库是它的「去会议域 + 基线化」快照。
用户说「同步一下」时，按本规则执行。

### 源工程

```
E:\Z_F_Data\Bobmao\会议系统-论坛\ForumConferenceClient
```

| 源 | 本仓库 |
|---|---|
| `src/{Domain,Application,Infrastructure,Shared}` | `dotnet-service/src/{Domain,Application,Infrastructure,Shared}` |
| `src/Presentation/MeetServer` | `dotnet-service/src/Presentation/WebApi` |
| `src/Presentation/meetvue` | `vue-app` |
| `tests/UnitTest` | `dotnet-service/tests/UnitTest` |
| `tests/e2e` | `dotnet-service/tests/e2e` |

### 排除清单（永不搬运）

- `src/**/Meet/**`、`src/Presentation/MeetServer/Endpoints/Meet/**` —— 会议域属其他客户业务
- `src/Presentation/{MeetClientAva,MeetClientNet,ConsoleApp}`、`meetvue.esproj`
- `meetvue/dist`、`deploy-out/`、`**/bin`、`**/obj`、`**/node_modules`、`.nuget/`、`.vs/`、`TestResults/`
- `appsettings.Local.json`（含真实 Key，只保留构建规则，不保留内容）
- 上游 `sql/` 不再同步（本仓库业务建表基线为 `java-service/sql/V*.sql` / `dotnet-service/sql/V*.sql`，**手工执行**；系统表 Java 走 `db/init.sql`，.NET 由 EF `EnsureCreated` 仅本地起库）
- `docs/reports`、`docs/plans`、`memory-bank`（历史文档，本仓库不保留）

### 必做改写（源 → 本仓库）

| 位置 | 改动 |
|---|---|
| 项目/命名空间 | `MeetServer` → `WebApi`（`WebApi.csproj`、`WebApi.http`、`using WebApi.Ai`） |
| 应用标识 | `AcadMeet` → `ThinkKit`（`DataProtectionConfig.ApplicationName`、`PublicEndpoints.AppName`、`AiConstants.UserAgent`、AI 系统提示词） |
| 数据库文件 | `app_data/MeetServer.db` → `app_data/WebApi.db` |
| 菜单种子 | 删 `MEET` / `TERMINAL` 根菜单及其子菜单、`MenuPermissions` 中 `meet:*` 映射、`SeedMeetOrgDataAsync` |
| 权限码 | 删 `PermissionCodes` 中 11 个 `Meet*`/`LiveWatch` 常量 |
| AI 聚合 | 删会议域聚合（`meet_info/room/topic/speech/speaker/live_watch`），只保留系统域：`notice`、`user`、`login_history`、`online_user`、`operation_log`、`role`、`menu` |
| 测试 | 删/改写会议相关用例（`MeetRoom*Tests`、Mapperly/VoProjection 的会议映射、会议菜单码） |
| 前端路由 | `router/index.ts` 只加 `aiRoutes`，不加 `meet*` |

### 同步顺序

1. `Domain` → `Application` → `Infrastructure` → `Shared`（`robocopy /E /XD Meet bin obj`）
2. `Presentation/MeetServer` → `Presentation/WebApi`，然后做上表改写
3. `tests`（去会议用例）；**SQL 不同步**（上游 `sql/` 不搬运；本仓库业务表基线为各自 `sql/V*.sql`，手工执行）
4. `vue-app/src`（先对比哈希，只搬差异文件）+ `package.json` 依赖 + `npm install`
5. `.agents/rules`（新增规则文件时同步，`skills` 里会议示例需去会议化）
6. 更新 `dotnet-service/README.md` 中受影响的说明

### 验证清单

```powershell
cd dotnet-service; dotnet build ThinkKit.slnx -m:1     # 0 error
& tests/UnitTest/bin/Debug/net11.0/UnitTest.exe      # 全绿（dotnet test 可能显示 0）
cd ../app; npm run build; npm run lint:colors        # 通过
```

- 启动后端：种子（菜单/AI 菜单）正常、启动期端点授权审计不报错、AI 工具面审计通过
- 冒烟：登录、`/api/ai/tools`、`/api/ai/providers`（无通道时 503 且有提示）、AI 页面可打开
- 全仓 `Meet|meet` 残留检查（排除 `docs/` 历史说明）应为 0

### 红线

1. 不操作 git（除非用户当次明确要求）。
2. 不把源工程的 `net10.0` 框架/包版本带回来：本仓库固定 `net11.0`（EF 11 / AutoWire 1.26 / Mapperly next.12 / Icu4C 79.1.1）。
3. 不把 `appsettings.Local.json`、真实 API Key 写入仓库或文档。
4. 会议域代码、菜单、SQL、前端路由一律不带入。

## Java 侧同步状态（2026-11-24）

- `java-service/` 已按 DDD-lite 重构，并复刻 .NET 的 AI 助手模块（`com.thinkkit.sysModule.sysAi`，18 个 `/ai/*` 端点、SSE、通道池、7 个只读聚合）。
- 后续上游 AI 变更（新聚合、工具面调整、SSE 事件字段）需同步到 Java；工具面仍保持「固定 2 个只读工具」红线。
- Java 的 AI 通道 Key 只存 `sys_ai_provider.api_key`（明文、仅管理员接口可读），与 .NET 一致。