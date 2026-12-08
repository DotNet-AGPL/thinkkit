# AOT / 裁剪友好约定

为未来适配 Native AOT / 裁剪（`PublishTrimmed` / `PublishAot`）铺路，同时提升可维护性。**当前未启用 AOT**，以下为编码约定，新代码必须遵守。

## 禁止（新增代码）
- 按名反射访问成员：`Type.GetProperty(string)`、`Type.GetMethod(string)`、`Type.GetField(string)`。
- 对未知类型使用 `Activator.CreateInstance(Type)`。
- `MakeGenericType` / `MakeGenericMethod`（除非运行在仅设计期执行的代码，如 `OnModelCreating`，且已评估）。
- 非泛型 `JsonStringEnumConverter`（反射式）；需要枚举转字符串时使用泛型版本或 DTO 用 `string` 字段。
- 控制器直接返回领域实体（见下）。

## 允许 / 推荐
- **EF 动态属性访问**：使用 `EF.Property<T>(entity, name)`，不要用 `Expression.Property(entity, name)`。
- **查询**：优先 LINQ / EF 翻译，避免手写字符串 SQL（BI 模块的受控动态 SQL 除外）。
- **映射**：优先源生成映射（如 Riok.Mapperly）或显式手写。
- **DI / 中介者**：`AutoWire`、`Mediator.SourceGenerator` 均为源生成，可直接使用。
- **序列化**：API 返回 DTO/VO；未来需要 AOT 时，为对外 DTO 建立 `System.Text.Json` 源生成上下文并挂到 `TypeInfoResolver`。

## 接口契约
- 控制器**禁止**直接返回领域实体（`Menu`、`Role`、`BiReport` 等）；一律返回模块内的 DTO/VO。
- 请求体也使用 DTO，不要用实体接收。
- 跨前后端类型以实体/VO 定义为准；前端类型仅供参考，若不一致以实体为准并在前端修正。

## 对象映射（Riok.Mapperly）
统一使用**内嵌私有 Mapper**：映射器作为 `[Mapper] private static partial class Mapper` 嵌在**拥有该映射的类型内部**（出参 VO / 入参 DTO），对外只暴露普通工厂方法（`From` / `ToEntity` / `ApplyTo`），外部感知不到 Mapperly。完整用法与检查清单见 `docs/guides/riok-mapperly-usage.md`。

- **版本**：`Riok.Mapperly` 统一为 `5.0.0-next.11`（`Application` 与 `Infrastructure` 保持一致，避免 `NU1605`）。
- **建模方向**：
  - 实体 → VO/DTO：由**目标 VO/DTO 拥有**，`public static XxxVo From(Entity e) => Mapper.Map(e);`
  - DTO → 实体：由**DTO 拥有**，`public Entity ToEntity(...) => Mapper.Create(this);` / `public void ApplyTo(Entity e) => Mapper.Apply(this, e);`
- **严格度**：出参用 `RequiredMappingStrategy.Target`；入参（DTO→实体）用 `RequiredMappingStrategy.Source`，并用 `[MapperIgnoreSource]` 显式忽略由业务逻辑处理的字段。
- **容器类必须 `partial`**：嵌套 Mapper 所在类型及其所有外层容器类型都要加 `partial`，否则生成代码无法合并。
- **IQueryable 投影**：投影方法（`ProjectTo...`）只能放在 Mapper 内，且**不能在投影方法上配置** `[MapProperty]`（`RMG065`）；须把配置写在同 Mapper 的私有对象映射方法上，投影会自动内联。仅在投影源为具名实体类型时可用；源为匿名联接类型时保持手写 `Select`。
- **转换逻辑**：枚举展示名、等级名、显示名拼接等转换**内嵌在各自 Mapper** 中复制（不建跨模块共享 Mapper）；确有必要时再考虑下沉到领域类型。
- **禁止纳入映射**：树构建/聚合统计/查库填充（`LOOKUP/FILL`）/动态结构（BI `Data`、`ParseJsonList<T>`）/实体→实体克隆，保持手写。
- **不要**用 `new` 逐字段手写 `From`/`ToVo`；新增映射一律走内嵌 Mapper；已被 Mapper 取代的私有手写映射方法应删除。

## 查询过滤器
- 本项目不再有全局查询过滤器（数据权限已移除）；逻辑删除/历史版本统一由查询侧 `.Current()` 显式过滤。
- 如需新增查询过滤器，表达式必须用 `EF.Property` 构建，禁止按名反射实体属性。
