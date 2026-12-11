# WebApi 层模板（Minimal API）

> 生成 ASP.NET Core Minimal API 端点，**不使用 MVC Controller**。
> 统一返回 `Result<T>` / `Result` 后调用 `.ToApiResult()`；分页返回 `Result<PageResult<T>>`。
> 所有端点默认要求认证（`Program.cs` 已配置全局 FallbackPolicy）；**每个端点必须显式声明访问规则**（启动期 fail-closed 审计，缺声明直接启动失败）。
> **业务标识使用 `code`**：详情/更新/删除均按 `code` 定位，不使用自增 `id`。
>
> ⭐ **核心约定**：**端点按页面命名**（`{PageName}Endpoints`），路由 = 聚合前缀 + 页面子路径（`{aggregate}/{page}`）。同一聚合多页时拆多个端点类，可共享同一 AppService。

## 文件位置

```
src/Presentation/WebApi/Endpoints/{Module}/{Module}Endpoints.cs
src/Presentation/WebApi/Endpoints/{Module}/{PageName}Endpoints.cs
src/Presentation/WebApi/Endpoints/ApiEndpoints.cs
```

> `{Module}` 为模块子目录（如 `Customer`）。
> 示例：`CustomerManageEndpoints.cs`（`customer/manage`）、`CustomerFileManageEndpoints.cs`（`customer/file-manage`）、`CustomerMaintainManageEndpoints.cs`（`customer/maintain-manage`）。

## 模块聚合（{Module}Endpoints.cs）

模块聚合**只负责组合**，不添加模块 URL 前缀：

```csharp
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Routing;

namespace Presentation.Endpoints.{Module};

/// <summary>{Module} 模块端点聚合</summary>
public static class {Module}Endpoints
{
    /// <summary>注册 {Module} 模块端点</summary>
    public static RouteGroupBuilder Map{Module}Endpoints(this RouteGroupBuilder api)
    {
        api.Map{PageName}Endpoints();
        // 其他页面端点继续在此追加

        return api;
    }
}
```

> 新模块还需在 `src/Presentation/WebApi/Endpoints/ApiEndpoints.cs` 中调用 `api.Map{Module}Endpoints();`。
> 已有模块新增页面时，只需在对应 `{Module}Endpoints.cs` 中追加 `api.Map{PageName}Endpoints();`。

## 页面端点（{PageName}Endpoints.cs）

```csharp
using Application.{Module}.{EntityName}.Dto;
using Application.{Module}.{EntityName}.Services;
using Application.{Module}.{EntityName}.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;
using Shared.Authorization;

namespace Presentation.Endpoints.{Module};

/// <summary>{中文名称}管理接口</summary>
public static class {PageName}Endpoints
{
    /// <summary>注册{中文名称}管理端点</summary>
    public static RouteGroupBuilder Map{PageName}Endpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/{aggregate}/{page}")
            .RequirePermission(PermissionCodes.{Module})
            .WithTags("{Module}", "{PageName}");

        group.MapGet("/page", async (
            {EntityName}AppService {entityName}AppService,
            int page = 1,
            int size = 10,
            string? keyword = null,
            string? {refEntity}Code = null) =>
        {
            var result = await {entityName}AppService.GetPagedAsync(page, size, keyword, {refEntity}Code);
            return Result<PageResult<{PageName}Vo.PageVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/code/{code}", async (
            string code,
            {EntityName}AppService {entityName}AppService) =>
        {
            var result = await {entityName}AppService.GetByCodeAsync(code);
            return Result<{PageName}Vo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapPost("", async (
            {PageName}Dto.SaveDto request,
            {EntityName}AppService {entityName}AppService) =>
        {
            var result = await {entityName}AppService.CreateAsync(request);
            return Result<{PageName}Vo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapPut("/code/{code}", async (
            string code,
            {PageName}Dto.SaveDto request,
            {EntityName}AppService {entityName}AppService) =>
        {
            var result = await {entityName}AppService.UpdateAsync(code, request);
            return Result<{PageName}Vo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapDelete("/code/{code}", async (
            string code,
            {EntityName}AppService {entityName}AppService) =>
        {
            await {entityName}AppService.DeleteAsync(code);
            return Result.Success().ToApiResult();
        })
        // 删除是敏感操作：端点级规则覆盖组级页面权限，需单独授权
        .RequirePermission(PermissionCodes.{PageName}Delete);

        group.MapGet("/options", async ({EntityName}AppService {entityName}AppService) =>
        {
            var result = await {entityName}AppService.GetOptionsAsync();
            return Result<List<{PageName}Vo.OptionVo>>.Success(result).ToApiResult();
        });

        group.MapPost("/batch-create", async (
            List<{PageName}Dto.SaveDto> request,
            {EntityName}AppService {entityName}AppService) =>
        {
            var result = await {entityName}AppService.BatchCreateAsync(request);
            return Result<{PageName}Dto.ImportResultDto>.Success(result).ToApiResult();
        });

        return group;
    }
}
```

## 端点一览

> 以下路径均相对于 `/api` 分组；前端 `request.ts` 的 `baseURL` 已配置为 `/api`，前端 API 文件不要再重复写 `/api`。

| 方法 | 路径 | 注册方式 | 返回类型 | 说明 |
|------|------|----------|----------|------|
| GET | `/{aggregate}/{page}/page` | `group.MapGet("/page", ...)` | `Result<PageResult<{PageName}Vo.PageVo>>` | 分页查询 |
| GET | `/{aggregate}/{page}/code/{code}` | `group.MapGet("/code/{code}", ...)` | `Result<{PageName}Vo.DetailVo>` | 详情 |
| POST | `/{aggregate}/{page}` | `group.MapPost("", ...)` | `Result<{PageName}Vo.DetailVo>` | 创建 |
| PUT | `/{aggregate}/{page}/code/{code}` | `group.MapPut("/code/{code}", ...)` | `Result<{PageName}Vo.DetailVo>` | 更新 |
| DELETE | `/{aggregate}/{page}/code/{code}` | `group.MapDelete("/code/{code}", ...).RequirePermission(PermissionCodes.{PageName}Delete)` | `Result` | 删除（软删除，需 `{aggregate}:{page}:delete`） |
| GET | `/{aggregate}/{page}/options` | `group.MapGet("/options", ...)` | `Result<List<{PageName}Vo.OptionVo>>` | 下拉选项 |
| POST | `/{aggregate}/{page}/batch-create` | `group.MapPost("/batch-create", ...)` | `Result<{PageName}Dto.ImportResultDto>` | 批量创建 |

## 绑定与依赖注入

- `AppService` 通过 lambda 参数注入，**不使用构造函数、字段或 `ControllerBase`**。
- 简单类型（`int` / `string` / `bool` / `DateTime` 等）默认从 query 或 route 绑定；复杂类型和 `List<T>` 默认从 JSON body 绑定。
- **不需要** `[FromQuery]`、`[FromBody]`、`[FromRoute]`。
- 集合根路径使用 `group.MapPost("", ...)`，不要写成 `/`，避免产生尾斜杠差异。
- 端点组显式声明授权方式（`using Shared.Authorization;`，权限码统一放 `PermissionCodes`）：
  - 管理端默认：`.RequirePermission(PermissionCodes.{Module})`（任意一个码命中即放行）
  - **危险操作（删除）** 🔒：在 DELETE 端点上覆盖组级规则 → `.RequirePermission(PermissionCodes.{PageName}Delete)`；同时在 `src/Shared/Authorization/PermissionCodes.cs` 的「危险操作」区新增常量
    `public const string {PageName}Delete = "{aggregate}:{page}:delete";`，与前端 `v-auth` 同码
  - 本人或管理权限：`.RequireSelfOrPermission("userCode", PermissionCodes.{Module})`
  - 跨页面共享的只读数据：`.AllowAnyAuthenticated()`
  - 仅超管：`.RequireAdminOnly()`
  - 公开端点：`.AllowAnonymous()`
- 使用 `.WithTags("{Module}", "{PageName}")` 标注 OpenAPI 分组。

## 响应转换

- 统一返回 `Result<T>` / `Result` 后调用 `.ToApiResult()`。
- `.ToApiResult()` 会把 `Result.Code` 同时作为 HTTP 状态码，保持 `{ code, message, data }` 响应包不变。
- **禁止**在端点内手写 `Results.Json`、`TypedResults.Ok` 或拼接 JSON 字符串。

## 复杂端点

- 默认使用内联 lambda，保持端点注册与业务调用在同一处可读。
- 极复杂逻辑可在同一文件内使用 `private static` 辅助方法，但端点仍用 `MapGet`/`MapPost`/`MapPut`/`MapDelete` 内联注册。
- **禁止**引入自定义端点属性、第三方端点生成器、程序集扫描或 `MapAll`。

## 占位符说明

| 占位符 | 说明 | 示例 |
|--------|------|------|
| {aggregate} | 聚合路由前缀（kebab-case） | customer |
| {page} | 页面子路由（kebab-case） | manage |
| {Module} | 模块名（PascalCase） | Customer |
| {EntityName} | 实体名（PascalCase，聚合名） | Order |
| {entityName} | 实体名（camelCase） | order |
| {PageName} | 页面名（PascalCase，端点类/大 Vo/Dto 命名） | CustomerManage |
| {中文名称} | 页面中文名 | 演讲管理 |
| {refEntity} | 关联实体名（camelCase） | category |

> ⚠️ 页面端点类只写相对路由（如 `/{aggregate}/{page}`），`/api` 前缀由 `ApiEndpoints` 统一提供；路由必须与前端 API 文件中的路径一致。
