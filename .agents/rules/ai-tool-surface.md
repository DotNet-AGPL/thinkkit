---
description: AI 工具面安全边界 - 只读、固定工具数量、新增能力需重新评估隔离
alwaysApply: true
---

## AI 工具面安全边界

### 核心原则

**L0（能力边界）是当前唯一的安全保证**，不是提示词。

> 模型能做的 = 我们给的只读查询能做的。
> 它读的每一列，管理员在管理页上本来就能看到。

提示词（"不要读写文件""不要联网"）只是**降噪**，不作为安全边界。判断标准：

> **假设提示词全部失效，系统还安全吗？** 答"不安全"就不是设计，是祈祷。

### 硬约束（会被启动审计拦截）

| 约束 | 实现 |
|---|---|
| 工具数量恒为 2（`search_tools` + `query_aggregate`） | `AiToolRegistry.Verify`，启动时校验，不符直接启动失败 |
| 聚合只能实现 `IAggregateQuery`（只有 `QueryAsync`） | 类型系统 + 上述审计 |
| 过滤/排序/分组字段必须命中白名单 | `AggregateQueryBase` 校验，未知字段直接报错 |
| 过滤值只作为常量参数化，不拼 SQL | EF 表达式树 |
| 底层异常不回给模型（防泄露表名/语句） | `AiChatAppService.ExecuteToolAsync` 只透传 `InvalidOperationException` |

### 双端一致性（2026-11-25）

Java `java-service/` 已实现同一套工具面（`com.thinkkit.sysModule.sysAi`）：

| 约束 | .NET | Java |
|---|---|---|
| 工具数量恒为 2 | `AiToolRegistry.Verify` | `AiToolRegistry.verify`（单测断言） |
| 聚合只读 | `IAggregateQuery.QueryAsync` | `AggregateQuery.query`（无写方法） |
| 字段白名单 | `AggregateQueryBase` | `AggregateQueryBase`（projectors / textFilters / ...） |
| 值只作参数化常量 | EF 表达式树 | MyBatis-Plus Lambda Wrapper |
| 可求和字段 | `MetricFields`（显式登记） | `metricFields()`（显式登记） |

**新增或变更工具能力必须两端同步评估**，只改一端视为未完成。

### 新增能力前必须重新评估

以下任意一项**都属于安全边界变更**，需要重新评估隔离档位（L1–L5），不能顺手加：

- 写操作工具（改会议、改角色、发公告、删数据）
- 服务端代码执行 / 脚本沙箱（`dotnet run x.cs` 等）
- 文件读写、文件导出、打包下载
- 任意 SQL / 任意字段名透传
- 外部 HTTP 调用、邮件、短信

**2026-11-21 决策**：代码执行方案（.NET 11 file-based apps + 目录/用户/命名空间隔离）评估后放弃——
"沙箱只是指定目录"无法限制绝对路径访问，而真实隔离（AppContainer / bwrap / 独立用户 ACL）
依赖未知的部署平台，且需凭据不落盘；收益（当前结果集仅几十行）不足以承担该风险。

### 允许的演进方向

结果集变大时，用**服务端下推**而不是代码执行：

- `total` / `hasMore` / `offset`：分页，让模型知道自己看到的是不是全量
- `distinct`：去重
- `fields` / `groupBy` / `metrics`：投影与下推聚合
