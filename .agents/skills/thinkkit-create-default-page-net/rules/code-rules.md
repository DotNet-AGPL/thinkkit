# C#/.NET 编码规范（dotnet-service）

## 项目架构

dotnet-service 采用 Clean Architecture（DDD）分层，自上而下依赖：

| 层 | 目录 | 职责 | 引用 |
|----|------|------|------|
| Presentation/WebApi | `src/Presentation/WebApi` | Minimal API 端点、Middleware、Config | 引用 Application、Domain |
| Application | `src/Application` | Service、DTO、VO | 引用 Domain |
| Domain | `src/Domain` | 实体（聚合根）、仓储接口、通用类型、领域服务 | 无项目依赖（Identity 抽象 + PolyType + AutoWire） |
| Infrastructure.Persistence | `src/Infrastructure/Persistence` | EF Core DbContext、EntityConfiguration、仓储实现（原 Data 层，已并入 Infrastructure） | 引用 Domain |
| Infrastructure | `src/Infrastructure` | JWT、安全、基础设施、持久化（Persistence） | 引用 Domain |

## 命名规范

| 类型 | 规范 | 示例 |
|------|------|------|
| 命名空间 | `{层}.{模块}.{页面}` | `Application.Customer.Customer.Services` |
| 类名 | PascalCase，文件名与类名一致 | `CustomerAppService.cs` |
| 方法名 | PascalCase，异步方法以 Async 结尾 | `GetPagedAsync`, `CreateAsync` |
| 属性 | PascalCase | `Name`, `DeptCode` |
| 私有字段 | 下划线前缀 + camelCase | `_customerRepository` |
| 常量 | PascalCase | `MaxRetryCount` |
| 接口 | `I` 前缀 | `ICustomerRepository` |
| 枚举 | PascalCase，成员 SCREAMING_SNAKE | `StatusEnum.ENABLED` |
| 布尔字段 | `Is`/`Has` 前缀 | `IsMain`, `IsAdmin`, `Deleted` |

## DI 注册规范（AutoWire 源生成器）

项目使用 AutoWire 源生成器自动注册服务，**无需手动注册到 ServiceCollection**：

| 场景 | 写法 |
|------|------|
| Service 类（Application 层） | `[Scoped]` |
| 仓储实现（Infrastructure.Persistence） | `[Scoped(typeof(IXxxRepository))]` |
| 拦截器等基础设施 | `[Scoped(typeof(XxxInterceptor))]` |

```csharp
// Application 层 AppService
[Scoped]
public class CustomerAppService
{
    private readonly ICustomerRepository _customerRepository;
    private readonly IUnitOfWork _unitOfWork;

    public CustomerAppService(ICustomerRepository customerRepository, IUnitOfWork unitOfWork)
    {
        _customerRepository = customerRepository;
        _unitOfWork = unitOfWork;
    }
}
```

## 仓储模式规范

- **接口**：Domain 层定义，继承 `IRepository<T>`（`T : IBaseEntity`），聚合根所在聚合文件夹内
- **实现**：Infrastructure.Persistence 层（`src/Infrastructure/Persistence`），继承 `RepositoryBase<T>` 并实现接口，`[Scoped(typeof(IXxxRepository))]`
- **基类方法**：`GetByIdAsync`, `GetPagedAsync`, `GetQueryable`, `Add`, `Update`, `Delete`
  - `Add(entity)`：仅新增新实体
  - `Update(old, next)`：关旧行 + 开新行（**一次原子调用**）
  - `Delete(entity)`：原地软删除（`Deleted=true` + `UpdateTime=now`，**不新增版本行**）
- **更新写法（关旧开新）**：`var next = old.Copy(); dto.ApplyTo(next); repo.Update(old, next);`（`old` 保持原样，改的是副本 `next`）
- **⭐ `ApplyTo` 语义**：普通可空字段 **null 覆盖**（支持清空）；`Id`/`Code` 等不可改字段用 `[MapperIgnoreSource]`；`Status`/`Sort`/布尔/枚举在 `ApplyTo` 里 `if (x.HasValue)` 判空保持原值，DTO 侧给非空默认值（如 `Name = string.Empty`）
- **查询**：通过 `GetQueryable()` 返回的 `IQueryable<T>` 组合 EF Core LINQ（逻辑删除/历史版本需显式 `.Current()`；数据权限已移除，无全局行过滤）
- **⭐ 版本化（拉链 / SCD2，全表统一）**：查询"当前版本"**必须**用扩展方法 `.Current()`（例：`await Entities.Current().Where(...).ToListAsync()`）；**不要**新增版本维度的全局过滤器

```csharp
public async Task<List<Customer>> GetByStatusAsync(string status)
{
    if (Enum.TryParse<Customer.StatusEnum>(status, true, out var statusEnum))
    {
        return await Entities.Where(x => x.Status == statusEnum).ToListAsync();
    }
    return new List<Customer>();
}
```

## EF Core 规范

### EntityConfiguration（IEntityTypeConfiguration<T>）

- 每个实体一个配置类，放入 `src/Infrastructure/Persistence/EntityConfigurations/{模块}/`
- 通过 `builder.ApplyConfigurationsFromAssembly` 自动注册（`AppDbContext.cs`），**无需手动添加 DbSet**
- 表名、列名与生成的 SQL 脚本严格一致（snake_case 列名）
- 所有 `BaseEntity` 标准字段必须显式映射列名

```csharp
public class CustomerConfiguration : IEntityTypeConfiguration<Customer>
{
    public void Configure(EntityTypeBuilder<Customer> builder)
    {
        builder.ToTable("biz_customer");

        builder.Property(x => x.Code).HasColumnName("code").HasMaxLength(50);
        builder.Property(x => x.Name).HasColumnName("name").HasMaxLength(100);
        // 枚举字段：HasMaxLength 映射为字符串列
        builder.Property(x => x.Status).HasColumnName("status").HasMaxLength(20);
        builder.Property(x => x.CreateTime).HasColumnName("create_time");
        builder.Property(x => x.UpdateTime).HasColumnName("update_time");
        builder.Property(x => x.Deleted).HasColumnName("deleted");
        builder.Property(x => x.CreateByCode).HasColumnName("create_by_code").HasMaxLength(50);
        builder.Property(x => x.UpdateByCode).HasColumnName("update_by_code").HasMaxLength(50);
        builder.Property(x => x.Remark).HasColumnName("remark").HasMaxLength(500);

        builder.HasIndex(x => x.Code);
        builder.HasIndex(x => x.DeptCode);
    }
}
```

### 查询规范

- **禁止手写 SQL**：不使用 `FromSqlRaw`、`ExecuteSqlRaw`
- **异步优先**：`ToListAsync`, `FirstOrDefaultAsync`, `CountAsync`, `AnyAsync`
- **分页**：`Skip/Take`，size 上限 500（`Math.Min(size, 500)`）
- **枚举条件**：先 `Enum.TryParse` 再比较，避免 `valueOf` 抛异常

```csharp
// 分页查询
var total = await query.CountAsync();
var records = await query
    .OrderBy(x => x.Sort)
    .ThenByDescending(x => x.CreateTime)
    .Skip((page - 1) * size)
    .Take(size)
    .Select(x => new CustomerManageVo.PageVo { Id = x.Id, Name = x.Name })
    .ToListAsync();

return new PageResult<CustomerManageVo.PageVo>
{
    Records = records,
    Total = total,
    Size = size,
    Current = page
};
```

## 实体规范

- 继承 `BaseEntity`（含 `Id/Code/CreateTime/UpdateTime/Deleted/CreateByCode/UpdateByCode/Remark`，以及版本字段 `Guid Uid` / `DateTime ValidFrom` / `DateTime? ValidTo`——**实体不要重复声明**）
- **必须** ⭐：实现 `ICopyable<T>`，内嵌 **Mapperly** 映射器且 **`[Mapper(UseDeepCloning = true)]`**（版本化"关旧开新"需真克隆；**漏实现会编译失败**，`RepositoryBase<T>` 约束 `where T : class, IBaseEntity, ICopyable<T>`）：
  ```csharp
  public partial class Customer : BaseEntity, ICopyable<Customer>
  {
      public Customer Copy() => CopyMapper.Copy(this);

      [Mapper(UseDeepCloning = true)]   // 缺此配置 → 同类型映射退化为 return source;（非克隆）
      private static partial class CopyMapper { public static partial Customer Copy(Customer source); }
  }
  ```
- **必须** ⭐：实体类声明为 `partial` 并加 `[GenerateShape]`（PolyType 储备），文件级 `using PolyType;`（不用全局 Using）
- **业务不变量放实体方法（富领域模型）**：仅依赖**自身状态**的规则做成实体方法（如 `SetStatus`/`ChangeParent`/`EnsureDeletable`），违规抛 `BusinessException`；EF 不映射方法，安全。
- **跨对象 / 需查库的规则放领域服务**：`Domain/{模块}/Aggregates/{聚合}/{聚合}DomainService.cs`，标 `[Scoped]`（Domain 已接 AutoWire，经组合根 `AddDomainServices()` 注册）；**只调用领域语义仓储方法，禁止 `GetQueryable()`**（避免 EF 渗入 Domain）。
- `CreateTime/UpdateTime/Deleted/CreateByCode/UpdateByCode` 由 `AutoFillSaveChangesInterceptor` 自动填充，**Service 无需设置**
- 枚举定义为**实体内嵌枚举**，属性加 `[JsonConverter(typeof(JsonStringEnumConverter))]` 确保 JSON 序列化为名称字符串
- 需要自定义编码前缀时重写 `GenerateCode()`

```csharp
/// <summary>客户实体</summary>
public class Customer : BaseEntity
{
    /// <summary>客户名称</summary>
    public string Name { get; set; } = string.Empty;

    /// <summary>状态</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    public StatusEnum Status { get; set; } = StatusEnum.ENABLED;

    /// <summary>所属部门编码</summary>
    public string? DeptCode { get; set; }

    /// <summary>排序</summary>
    public int Sort { get; set; }

    /// <summary>生成编码</summary>
    public override string GenerateCode()
    {
        return $"CUS{base.GenerateCode()}";
    }

    /// <summary>状态枚举</summary>
    public enum StatusEnum
    {
        ENABLED,
        DISABLED
    }
}
```

## Service 规范

- `[Scoped]` 自动注册，构造函数注入仓储接口 + `IUnitOfWork`
- **只注入仓储接口，禁止注入其他 Service**（避免循环依赖）
- 数据变更后调用 `await _unitOfWork.CommitAsync()`
- 业务异常抛 `BusinessException(ResultCode.Xxx, "消息")`
- 创建时若实体有 Code 字段，调用 `entity.Code = entity.GenerateCode()`

### 命名空间遮蔽处理（Service 文件必须遵循）⭐

Application 层目录为 `Application/{Module}/{EntityName}/Services`，命名空间段 `{EntityName}` 会遮蔽 Domain 中同名的实体类型。**Service 文件必须使用块作用域命名空间并在内部声明类型别名**：

```csharp
namespace Application.{Module}.{EntityName}.Services
{
    using {EntityName} = Domain.{Module}.Aggregates.{EntityName}Aggregate.{EntityName};

    [Scoped]
    public class {EntityName}AppService { ... }
}
```

> ⚠️ 别名必须在命名空间体内声明才生效。文件级（编译单元级）`using` 别名会被外层命名空间成员（`{EntityName}` 命名空间段）优先解析，导致 `{EntityName}.StatusEnum` 等引用报错。

```csharp
public async Task<Customer> CreateAsync(CustomerManageDto.SaveDto dto)
{
    var exists = await _customerRepository.ExistsByNameAsync(dto.Name);
    if (exists)
        throw new BusinessException(ResultCode.BadRequest, "客户名称已存在");

    var entity = new Customer
    {
        Code = new Customer().GenerateCode(),
        Name = dto.Name,
        Status = ...,
        DeptCode = dto.DeptCode,
        Sort = dto.Sort ?? 0
    };

    _customerRepository.Add(entity);
    await _unitOfWork.CommitAsync();
    return entity;
}
```

## Minimal API 端点规范

端点采用三层组合，**禁止新增 MVC Controller、程序集扫描或第三方端点生成器**：

| 层级 | 文件 | 职责 |
|------|------|------|
| 组合入口 | `src/Presentation/WebApi/Endpoints/ApiEndpoints.cs` | `app.MapGroup("/api")`，注册各模块聚合 |
| 模块聚合 | `src/Presentation/WebApi/Endpoints/{Module}/{Module}Endpoints.cs` | 只组合本模块页面端点，不添加模块 URL 前缀 |
| 页面端点 | `src/Presentation/WebApi/Endpoints/{Module}/{PageName}Endpoints.cs` | `MapGroup("/{aggregate}/{page}")` + 直接 `MapGet` / `MapPost` / `MapPut` / `MapDelete` |

- **按页面命名**：`{PageName}Endpoints`（如 `CustomerManageEndpoints`、`CustomerFileManageEndpoints`）
- 页面端点类为 `static class`，注册方法返回 `RouteGroupBuilder`；同一聚合多页时拆多个端点类，可共享同一个 AppService
- 端点组**必须**显式声明访问规则（启动期 fail-closed 审计）：`.RequirePermission(PermissionCodes.X)` / `.RequireSelfOrPermission("userCode", X)` / `.AllowAnyAuthenticated()` / `.RequireAdminOnly()` / `.AllowAnonymous()`
- **删除是敏感操作** 🔒：DELETE 端点必须用端点级 `.RequirePermission(PermissionCodes.{PageName}Delete)` 覆盖组级页面权限，权限码 `{aggregate}:{page}:delete` 与前端删除按钮 `v-auth` 同码
- `AppService` 通过 lambda 参数注入（`[Scoped]` 自动注册），**不使用构造函数/字段**
- 简单类型默认从 query/route 绑定，复杂类型默认从 JSON body 绑定；**不需要** `[FromQuery]` / `[FromBody]` / `[FromRoute]`
- 统一返回 `Result<T>` / `Result` 后调用 `.ToApiResult()`；分页返回 `Result<PageResult<T>>`
- 极复杂端点可在同文件内用 `private static` 辅助方法拆分，但端点仍内联注册；**禁止**自定义端点属性、扫描器或 `MapAll`

```csharp
using Application.Customer.Customer.Services;
using Application.Customer.Customer.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;
using Shared.Authorization;

namespace Presentation.Endpoints.Customer;

/// <summary>客户管理接口</summary>
public static class CustomerManageEndpoints
{
    /// <summary>注册客户管理端点</summary>
    public static RouteGroupBuilder MapCustomerManageEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/customer/manage")
            .RequirePermission(PermissionCodes.Customer)
            .WithTags("Customer", "CustomerManage");

        group.MapGet("/page", async (
            CustomerAppService customerAppService,
            int page = 1,
            int size = 10,
            string? keyword = null,
            string? status = null) =>
        {
            var result = await customerAppService.GetPagedAsync(page, size, keyword, status);
            return Result<PageResult<CustomerManageVo.PageVo>>.Success(result).ToApiResult();
        });

        return group;
    }
}
```

> 模块聚合只调用 `api.Map{PageName}Endpoints();`；新模块还需在 `ApiEndpoints.cs` 中注册模块聚合。页面端点不要重复添加 `/api` 前缀。

## DTO/VO 规范 ⭐

- **每页一个大 Vo + 一个大 Dto**，命名按页面：`{PageName}Vo` / `{PageName}Dto`
- 一个页面对应的**所有出参**内嵌进大 Vo，**所有入参**内嵌进大 Dto
- 内嵌命名（保留 `Vo`/`Dto` 后缀）：
  - 列表 → `PageVo`；详情 → `DetailVo`
  - 下拉选项 → 语义化 `*OptionVo`（如 `TopicOptionVo`/`RoomOptionVo`/`SpeakerOptionVo`）
  - 创建/更新 → `SaveDto`
  - 导入结果 → `ImportResultDto`（含 `ImportErrorDto`）
  - 子实体/子项 → `{Sub}Vo` / `{Sub}Dto`
- **无请求体 Dto 的页面不建 Dto**
- 属性使用简单 getter/setter，初始化默认值
- **必须** ⭐：大 Vo/大 Dto 及其**所有 public 内嵌类**声明为 `partial` 并加 `[GenerateShape]`（PolyType 储备），文件级 `using PolyType;`（不用全局 Using）
- 枚举字段在 DTO/VO 中使用 `string`（前端直接传名称字符串，Service 负责 `Enum.TryParse`）
- 普通查询参数类型（如 `Keyword`）可保持平级结构，不属大 Vo/Dto 契约

```csharp
// Vo/{PageName}Vo.cs
public class CustomerManageVo
{
    /// <summary>列表项</summary>
    public class PageVo { public long Id { get; set; } public string? Name { get; set; } }

    /// <summary>详情</summary>
    public class DetailVo { public long Id { get; set; } public string? Name { get; set; } public List<ContactVo>? Contacts { get; set; } }

    /// <summary>下拉选项</summary>
    public class OptionVo { public string Value { get; set; } = string.Empty; public string Label { get; set; } = string.Empty; }

    /// <summary>子实体</summary>
    public class ContactVo { public string? Name { get; set; } }
}

// Dto/{PageName}Dto.cs
public class CustomerManageDto
{
    public class SaveDto
    {
        public string? Code { get; set; }
        public string? Name { get; set; }
        public List<ContactDto>? Contacts { get; set; }
    }

    public class ContactDto { public string? Name { get; set; } }

    public class ImportResultDto
    {
        public int Total { get; set; }
        public int Success { get; set; }
        public int Failed { get; set; }
        public List<ImportErrorDto> Errors { get; set; } = new();
    }

    public class ImportErrorDto { public int Row { get; set; } public string? Field { get; set; } public string? Message { get; set; } }
}
```

## 软删除与版本化规范

- 所有实体继承 `BaseEntity`，使用 `Deleted`（bool）逻辑删除
- **删除 = 原地软删除**：只置 `Deleted=true` + `UpdateTime=now`（`IBaseEntityExtensions.SoftDelete()`），**不新增版本行**（`Deleted` 属"实体级状态"，与 CreateTime/CreateBy 同类）
- 已删除/历史版本由查询侧显式 `.Current()` 过滤（`ValidTo == null && !Deleted`）；**无全局查询过滤器**（数据权限已移除）；Identity 的 `Users` 查询由 `AppUserStore` 统一走 `.Current()`
- **更新 = `Update(old, next)`**（一次调用完成关旧开新）；`old` 保持原样，`next = old.Copy()` 后改副本
- **当前版本查询用 `.Current()`**（`Entities.Current()...`）；**不新增**版本维度的全局过滤器
- **删除主表时级联软删除"本聚合的子表"**：由各聚合仓库覆盖 `RepositoryBase.CascadeDeleteChildren(T)` 实现（与主表**同一操作**＝原地软删除），调用方无需关心
  - **子表定义**：同一聚合内的子实体（DbSet 只在该聚合仓库暴露、由该聚合页面维护）——`Department→Post`、`Role→RoleMember/RoleMenu`、`User→UserDepartment`、`BiReport→BiQueryHistory`、`BiReport→BiQueryHistory`
  - **不级联**：独立聚合之间的**逻辑关联**（靠 `Code` 引用）——`Customer↔Category`、`Category↔Tag/Order`、`Tag↔Order`；有引用时用 `EnsureDeletable` 阻止删除
  - `Menu` 自引用子菜单：**禁止删除**（`MenuDomainService.EnsureDeletableAsync`）

## 响应封装

| 类型 | 用途 |
|------|------|
| `Result` / `Result<T>` | 统一响应，`{ code, message, data }` |
| `PageResult<T>` | 分页结果，`{ records, total, size, current }`（camelCase 序列化） |
| `BusinessException` | 业务异常，配合 `ResultCode` 常量 |
| `ResultCode.Success / BadRequest / NotFound / Error` | 响应码 |

Minimal API 端点通过 `Presentation.Results.ResultExtensions.ToApiResult()` 返回，`Result.Code` 同时作为 HTTP 状态码；禁止在端点内手写 JSON。

JSON 序列化：`JsonNamingPolicy.CamelCase`（`JsonConfig.cs`），前端接收 camelCase 字段。