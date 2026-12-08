# Domain 层模板（实体 + 仓储接口）

> 生成 Domain 层的聚合根实体、子实体和仓储接口。
> 实体继承 `BaseEntity`（自动获得 `Id/Code/CreateTime/UpdateTime/Deleted/CreateByCode/UpdateByCode/Remark`）。
> **业务标识使用 `code`**。命名空间不使用 `ThinkKit` 前缀。

## 文件位置

```
src/Domain/{Module}/Aggregates/{EntityName}Aggregate/
├── {EntityName}.cs            # 聚合根实体
├── {SubEntity}.cs             # 子实体（有子实体时生成）
└── I{EntityName}Repository.cs # 仓储接口
```

## 实体（{EntityName}.cs）

> 本项目实体使用 `[Description]` 注解（`EntityMeta` 种子元数据依赖）、`[DynamicDependency]` 构造函数，并**必须**加 `[GenerateShape]` + `partial`（PolyType 储备；文件级 `using PolyType;`，不用全局 Using）。

```csharp
using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.{Module}.Aggregates.{EntityName}Aggregate;

/// <summary>{中文名称}实体 - 聚合根</summary>
[Description("{中文名称}实体 - 聚合根")]
[GenerateShape]
public partial class {EntityName} : BaseEntity, ICopyable<{EntityName}>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof({EntityName}))]
    public {EntityName}() { }

    /// <summary>版本化：生成同型副本（关旧开新用；Mapperly 源生成深克隆）</summary>
    public {EntityName} Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆，否则退化为 return source;）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial {EntityName} Copy({EntityName} source);
    }

    /// <summary>{字段中文名}</summary>
    [Description("{字段中文名}")]
    public string Name { get; set; } = string.Empty;

    /// <summary>{字段中文名}</summary>
    [Description("{字段中文名}")]
    public int Sort { get; set; }

    // 枚举字段（可选）：定义为内嵌枚举
    /// <summary>{字段中文名}</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("{字段中文名}")]
    public StatusEnum Status { get; set; } = StatusEnum.ENABLED;

    // 关联字段（备注含"关联"关键字时生成，存编码）
    /// <summary>{关联实体中文名}编码</summary>
    [Description("{关联实体中文名}编码")]
    public string? {RefEntity}Code { get; set; }

    // 其他业务字段：按 MD 文档字段列表逐个生成（见下方字段映射）

    /// <summary>状态枚举</summary>
    public enum StatusEnum
    {
        ENABLED,
        DISABLED
    }
}
```

> **编码生成**：默认继承 `BaseEntity.GenerateCode()`（时间戳+序号），仅在需要业务前缀时才重写。本项目管理端多数字段不做编码限制。

## 版本化（拉链 / SCD2）约定（**全表统一**）

- 实体**必须**实现 `ICopyable<TSelf>`（内嵌 Mapperly 映射器，`[Mapper(UseDeepCloning = true)]`）；**漏实现会编译失败**（`RepositoryBase<T>` 的泛型约束 `where T : class, IBaseEntity, ICopyable<T>`）。
- 版本字段由 `BaseEntity`/`IBaseEntity` 提供，**实体不要重复声明**：`Guid Uid`（跨版本不变）、`DateTime ValidFrom`、`DateTime? ValidTo`。
- **更新（关旧开新）**：先取当前行 → `Copy` → 改**副本** → `Update(old, next)`（**一次原子调用**）：
  ```csharp
  var old  = await repo.GetByCodeAsync(code);
  var next = old.Copy();          // Mapperly 深克隆
  dto.ApplyTo(next);              // 改副本；old 保持原样（历史版本）
  repo.Update(old, next);         // 关旧(old.ValidTo=now) + 开新(next.Id=0; ValidFrom=UpdateTime=old.ValidTo; ValidTo=null)
  await _unitOfWork.CommitAsync();
  ```
- **删除 = 原地软删除**：`repo.Delete(old)` → `old.Deleted=true; old.UpdateTime=now`（**不新增版本行**；`Deleted` 属实体级状态）。
- **查询"当前版本"必须用扩展方法 `.Current()`**（例：`Entities.Current().Where(...)`）；**不要**新增版本维度的全局过滤器。
- 业务键唯一索引为**部分唯一**：`WHERE valid_to IS NULL AND deleted = 0`；`Uid` 的当前行唯一：`UNIQUE(Uid) WHERE valid_to IS NULL`。

## 字段映射规则

| 实体类型 | C# 类型 | 默认值 |
|----------|---------|--------|
| 文本 | `string`（非空） / `string?`（可空） | `= string.Empty;` / 无 |
| 长文本 | `string?` | 无 |
| 整数 | `int` / `int?` | `= 0;` / 无 |
| 小数 | `decimal` / `decimal?` | `= 0m;` / 无 |
| 布尔 | `bool` | `= false;` |
| 日期 | `DateTime?` | 无 |
| 日期时间 | `DateTime` / `DateTime?` | 无 |
| 下拉 | 内嵌枚举 + `[JsonConverter(JsonStringEnumConverter)]` | 指定默认成员 |
| 图片/附件 | `string?` | 无 |
| 关联字段 | `string?`（存编码） | 无 |

## 子实体（{SubEntity}.cs）

```csharp
using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.{Module}.Aggregates.{EntityName}Aggregate;

/// <summary>{子实体中文名}实体</summary>
[Description("{子实体中文名}实体")]
[GenerateShape]
public partial class {SubEntity} : BaseEntity, ICopyable<{SubEntity}>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof({SubEntity}))]
    public {SubEntity}() { }

    /// <summary>版本化：生成同型副本（必带；Mapperly UseDeepCloning=true 才真克隆）</summary>
    public {SubEntity} Copy() => CopyMapper.Copy(this);

    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial {SubEntity} Copy({SubEntity} source);
    }

    /// <summary>主表编码（关联主表 Code）</summary>
    [Description("主表编码")]
    public string {Parent}Code { get; set; } = string.Empty;

    /// <summary>{字段中文名}</summary>
    [Description("{字段中文名}")]
    public string Name { get; set; } = string.Empty;
}
```

## 仓储接口（I{EntityName}Repository.cs）

```csharp
using Domain.Common;

namespace Domain.{Module}.Aggregates.{EntityName}Aggregate;

/// <summary>{中文名称}仓库接口</summary>
public interface I{EntityName}Repository : IRepository<{EntityName}>
{
    /// <summary>按编码获取</summary>
    Task<{EntityName}?> GetByCodeAsync(string code);

    /// <summary>按编码列表批量获取</summary>
    Task<List<{EntityName}>> GetByCodesAsync(List<string> codes);

    /// <summary>名称唯一性校验</summary>
    Task<bool> ExistsByNameAsync(string name, string? excludeCode = null);

    /// <summary>编码唯一性校验</summary>
    Task<bool> ExistsByCodeAsync(string code, string? excludeCode = null);

    // 关联字段查询（有关联字段时生成）
    /// <summary>按{关联实体中文名}编码获取列表</summary>
    Task<List<{EntityName}>> GetBy{RefEntity}CodeAsync(string {refEntity}Code);

    // ========== 子实体方法（有子实体时生成） ==========

    /// <summary>按主表编码获取{子实体中文名}列表</summary>
    Task<List<{SubEntity}>> Get{SubEntity}sAsync(string {parent}Code);

    /// <summary>添加{子实体中文名}</summary>
    void Add{SubEntity}({SubEntity} entity);

    /// <summary>更新{子实体中文名}（关旧开新）</summary>
    void Update{SubEntity}({SubEntity} old, {SubEntity} updated);

    /// <summary>删除{子实体中文名}（软删除）</summary>
    void Delete{SubEntity}({SubEntity} entity);
}
```

## 占位符说明

| 占位符 | 说明 | 示例 |
|--------|------|------|
| {Module} | 模块名（PascalCase） | Customer |
| {EntityName} | 实体名（PascalCase） | Customer |
| {中文名称} | 实体中文名 | 会议信息 |
| {refEntity} | 关联实体名（camelCase） | category |
| {RefEntity} | 关联实体名（PascalCase） | Category |
| {SubEntity} | 子实体名（PascalCase） | CustomerContact |
| {parent} | 主实体名（camelCase） | customer |
| {Parent} | 主实体名（PascalCase） | Customer |
