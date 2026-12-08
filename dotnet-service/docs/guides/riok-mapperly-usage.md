# Riok.Mapperly 使用指南

本仓库统一使用 [Riok.Mapperly](https://mapperly.riok.app/) 做对象映射。本文档是**写代码时必须遵守**的约定与用法速查。

相关约定另见 `.agents/rules/aot-conventions.md` 的「对象映射（Riok.Mapperly）」一节。

---

## 1. 是什么

Mapperly 是一个 **C# 源生成器**：你只声明映射方法签名，编译期生成实现，**运行时零反射**，因此对 Native AOT / 裁剪友好。

- 心智模型：给出「输入类型 → 输出类型」的签名，编译器按成员名自动配对并生成赋值代码。
- 不是运行时 DI 服务，本质是「自动写赋值代码」。

## 2. 安装与版本

- 包名：`Riok.Mapperly`（生成器 + 抽象）。
- 本仓库版本统一为 **`5.0.0-next.11`**，`Application` 与 `Infrastructure` 必须一致，否则触发 NuGet `NU1605` 降级警告。
- 属性命名空间：`using Riok.Mapperly.Abstractions;`。

```xml
<PackageReference Include="Riok.Mapperly" Version="5.0.0-next.11" />
```

## 3. 核心约定：内嵌私有 Mapper

**映射器作为 `[Mapper] private static partial class Mapper`，嵌在「拥有该映射的类型」内部**，对外只暴露普通工厂方法，外部感知不到 Mapperly。

```csharp
using Riok.Mapperly.Abstractions;
using SysFileEntity = Domain.Storage.Aggregates.SysFileAggregate.SysFile;

namespace Application.Storage.Files.Vo;

public partial class SysFileVo                 // ← 必须 partial
{
    public long Id { get; set; }
    public string Name { get; set; } = string.Empty;
    public string Url { get; set; } = string.Empty;

    public static SysFileVo From(SysFileEntity f) => Mapper.Map(f);   // 对外契约

    #region Mapper 内嵌封装（私有，外部感知不到）
    [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
    private static partial class Mapper                            // ← 固定名 Mapper
    {
        [MapProperty(nameof(SysFileEntity.OriginalFileName), nameof(SysFileVo.Name))]
        [MapPropertyFromSource(nameof(SysFileVo.Url), Use = nameof(MapUrl))]
        public static partial SysFileVo Map(SysFileEntity f);

        private static string MapUrl(SysFileEntity f) => $"/files/{f.FilePath}";
    }
    #endregion
}
```

> **关键坑**：嵌套 Mapper 所在类型及其**所有外层容器类型**都必须加 `partial`，否则生成代码无法合并（`CS0101` / `CS0579`）。例如 `CustomerManageVo`（容器）与 `PageVo`、`DetailVo`（嵌套）都要 `partial`。

## 4. 方向归属

映射方法属于那个「在依赖方向上同时能看到源与目标、且作为映射结果对外交付」的类型：

| 方向 | 归属 | 对外方法 |
|---|---|---|
| 实体 → VO/DTO（出参） | 目标 VO/DTO | `public static XxxVo From(Entity e) => Mapper.Map(e);` |
| DTO → 实体（入参，新建） | DTO | `public Entity ToEntity(string code) => ...` |
| DTO → 实体（入参，更新已有实例） | DTO | `public void ApplyTo(Entity e) => Mapper.Apply(this, e);` |

DTO 因为同时能看到实体与前端字段，是「入方向」的自然归属；VO 同时能看到实体与展示字段，是「出方向」的自然归属。

## 5. 成员配置属性速查

| 属性 | 作用 |
|---|---|
| `[MapProperty(src, tgt)]` | 显式指定一对一映射（改名、改类型） |
| `[MapProperty(src, tgt, Use = nameof(M))]` | 用自定义方法做该成员映射 |
| `[MapPropertyFromSource(tgt, Use = nameof(M))]` | 目标成员由整个源对象计算 |
| `[MapperIgnoreSource(nameof(X))]` | 忽略源成员 |
| `[MapperIgnoreTarget(nameof(X))]` | 忽略目标成员（保留默认值，由业务填充） |
| `[MapperIgnore]` | 标在成员/转换方法上，全局忽略 |
| `[MapperIgnoreObsoleteMembers(...)]` | 忽略 `[Obsolete]` 成员 |
| `[MapperRequiredMapping(...)]` | 方法级覆盖严格度 |
| `[MapDerivedType]` | 多态/派生类型分派 |
| `[ObjectFactory]` | 自定义目标实例创建 |
| `[MapperConstructor]` | 指定构造函数 |
| `[UseMapper]` / `[IncludeMappingConfiguration]` | 组合/复用配置 |
| `[BeforeMap]` / `[AfterMap]` | 映射前后钩子 |
| `[NamedMapping]` / `[UserMapping]` | 给用户自定义方法命名/声明 |

## 6. 严格度 `RequiredMappingStrategy`

默认是 `Both`（源与目标所有成员都必须映射），通常过严。本仓库约定：

- **出参（实体 → VO）**：`RequiredMappingStrategy.Target` —— 目标字段必须全部填满；源多出来的字段不管。
- **入参（DTO → 实体）**：`RequiredMappingStrategy.Source` —— 源字段必须全部落库；目标多出来的字段不管，用 `[MapperIgnoreSource]` 显式忽略由业务逻辑处理的字段。

```csharp
[Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
private static partial class Mapper
{
    [MapperIgnoreSource(nameof(SaveDto.Code))]     // Code 由业务生成/校验
    [MapperIgnoreSource(nameof(SaveDto.Sort))]
    public static partial CustomerEntity Create(SaveDto dto);
}
```

> 未映射诊断默认是 **warning**；如需门禁，可在 MSBuild 里把对应 `RMG` 诊断提级为 error。

## 7. 集合与嵌套

- 集合（`List`/数组/`IEnumerable`）自动逐元素映射，元素复用同 Mapper 里的对象映射方法。
- 嵌套对象自动递归，按名匹配子成员。

```csharp
public static partial UserPagedModel[] MapArray(IEnumerable<AppUser> entities);
```

## 8. IQueryable 投影（替代手写 `Select`）

把映射编译为 `Expression`，EF 只 `SELECT` 目标用到的列：

```csharp
[Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
private static partial class Mapper
{
    public static partial IQueryable<CustomerManageVo.PageVo> Project(IQueryable<Customer> query);

    // 配置必须写在这个私有“对象映射”方法上，投影会自动内联
    [MapperIgnoreTarget(nameof(CustomerManageVo.PageVo.CategoryName))]
    [MapperIgnoreTarget(nameof(CustomerManageVo.PageVo.Tags))]
    private static partial CustomerManageVo.PageVo Map(Customer x);
}
```

调用侧：

```csharp
var records = await CustomerManageVo.PageVo.Project(
        query.OrderBy(x => x.Sort).Skip((page - 1) * size).Take(size))
    .ToListAsync();
```

限制（务必知道）：

- **不能在投影方法上配置** `[MapProperty]` 等（`RMG065`）；配置写在同 Mapper 的私有对象映射方法上，投影会内联它。
- 投影模式下：`[ObjectFactory]`、`AllowNullPropertyAssignment`、`ThrowOnPropertyMappingNullMismatch`、引用处理、深克隆、枚举 `ByName` 均不生效。
- 自定义方法必须能内联到表达式树，否则报 `RMG068`（5.x 默认 warning）。
- **源为匿名联接类型时不可用**，保持手写 `Select`（如 `CustomerAppService` 的 join 投影）。

## 9. 更新已有实例与条件合并

`void` 方法 + 目标在第二个参数，即「映射到已有对象」：

```csharp
public static partial void Apply(SaveDto dto, CustomerEntity entity);
```

只覆盖非空源字段（`?? entity.X` 语义）用 `AllowNullPropertyAssignment = false`：

```csharp
[Mapper(AllowNullPropertyAssignment = false, RequiredMappingStrategy = RequiredMappingStrategy.Source)]
private static partial class Mapper
{
    [MapperIgnoreSource(nameof(SpeechDto.NonSelfRemark))]
    public static partial void Apply(SpeechDto dto, CustomerEntity entity);
}
```

非 Mapperly 能表达的业务语义（如 `dto.Sort ?? entity.Sort`、`isSelf ? null : dto.NonSelfRemark`、枚举解析）在包装方法里写：

```csharp
public void ApplyTo(CustomerEntity entity)
{
    Mapper.Apply(this, entity);
    entity.IsEnabled = IsEnabled ?? entity.IsEnabled;
    entity.AttendanceRate = ParseAttendanceRate(AttendanceRate);
}
```

## 10. 枚举与转换

Mapperly **不会**自动做 enum↔string。本仓库约定转换逻辑**内嵌在各自 Mapper 中复制**（不建跨模块共享 Mapper）：

```csharp
[MapProperty(nameof(Entity.Status), nameof(Vo.Status), Use = nameof(StatusToString))]
public static partial Vo Map(Entity e);

private static string StatusToString(Entity.StatusEnum value) => value.ToString();
```

等级名/显示名拼接等同样用 `[MapPropertyFromSource(..., Use = ...)]` 或 `[MapProperty(..., Use = ...)]`。

## 11. 查看生成的代码

排查字段是否漏映射时，构建时输出生成文件：

```powershell
dotnet build src\Application\Application.csproj -t:Rebuild `
  -p:EmitCompilerGeneratedFiles=true `
  -p:CompilerGeneratedFilesOutputPath="C:\Users\Think\AppData\Local\Temp\mapperly-gen"
```

生成文件位于 `<输出目录>\Riok.Mapperly\Riok.Mapperly.MapperGenerator\*.g.cs`。

> 注意：用完请清理，不要把这些 `.g.cs` 留在项目目录内被误编译。

## 12. 常见诊断

| 诊断 | 含义 | 处理 |
|---|---|---|
| `RMG012` | 目标成员在源类型上找不到 | 加 `[MapProperty]`/`[MapPropertyFromSource]` 或 `[MapperIgnoreTarget]` |
| `RMG020` | 源成员未被映射 | 用 `[MapperIgnoreSource]` 显式忽略，或补映射 |
| `RMG013` | 目标类型没有可用的可映射构造函数 | 提供无参构造 / `[MapperConstructor]` / `[ObjectFactory]` |
| `RMG065` | 在投影方法上做了对象映射配置 | 把配置移到私有对象映射方法 |
| `RMG068` | 自定义方法无法内联进投影 | 改为 `static` 表达式体、避免 method group |
| `RMG072` | `Use` 引用的方法签名与源/目标类型不匹配 | 修正方法参数类型 |

## 13. 不纳入 Mapperly 的场景（保持手写）

- 树构建 / 层级组装（`BuildTree` 等）。
- 聚合统计（`GroupBy`、计数、`Math.Round` 等）。
- 查库填充（LOOKUP/FILL：填充显示名、授权用户、部门名等）。
- 动态结构（BI `List<Dictionary<string,object?>>`、`ParseJsonList<T>`）。
- 实体 → 实体的克隆（保留在服务内手写）。
- 涉及祖先维护、差异同步等业务逻辑的 DTO→实体（保留在服务内手写）。

## 14. 本仓库示例索引

| 场景 | 文件 |
|---|---|
| 纯实体内嵌 Mapper + 计算字段 | `src/Application/Storage/Files/Vo/SysFileVo.cs` |
| 入参双方法（Create/Apply）+ bool↔int | `src/Application/Audit/OperationConfigs/Dto/OperationConfigDtos.cs` |
| 投影 + 改名 + 枚举 | `src/Application/Customer/Customer/Vo/CustomerManageVo.cs` |
| 投影配置内联 | `src/Application/Identity/Users/Vo/UserVo.cs` |
| 条件合并（AllowNullPropertyAssignment=false） | `src/Application/Customer/Customer/Dto/CustomerManageDto.cs` |
| DTO→实体 + 附加业务处理 | `src/Application/Customer/Customer/Dto/CustomerManageDto.cs` |

## 15. 新增映射检查清单

- [ ] 映射器是 `[Mapper] private static partial class Mapper`，内嵌在归属类型内。
- [ ] 归属类型及其所有外层容器都加了 `partial`。
- [ ] 出参用 `Target`、入参用 `Source` 严格度。
- [ ] 由业务逻辑处理的源字段已 `[MapperIgnoreSource]`；由业务填充的目标字段已 `[MapperIgnoreTarget]`。
- [ ] 枚举/展示名转换在 Mapper 内以 `Use` 方法实现。
- [ ] 投影配置写在私有对象映射方法上，未写在 `Project` 上。
- [ ] 对外只暴露 `From` / `ToEntity` / `ApplyTo`，不泄露 Mapperly 类型。
- [ ] 已删除被取代的私有手写映射方法。
- [ ] `dotnet build` 无 `RMG` 告警；新增/改造后补等价性单测。
