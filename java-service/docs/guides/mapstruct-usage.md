# MapStruct 使用指南（java-service）

本仓库 Java 端统一使用 [MapStruct](https://mapstruct.org/) 做对象映射，**一比一复刻 .NET 端 Riok.Mapperly 的规范**。
本文档是写代码时必须遵守的约定与用法速查；.NET 侧对应文档见 `dotnet-service/docs/guides/riok-mapperly-usage.md`。

---

## 1. 是什么

MapStruct 是 Java 的**编译期注解处理器**：只声明映射方法签名，编译期生成实现类（`target/generated-sources/annotations/...`），**运行期零反射**。与 Mapperly 同属「自动写赋值代码」，不是运行时 DI 服务。

- 版本：`1.6.3`（`pom.xml` 的 `mapstruct.version`）
- 注解包：`org.mapstruct.*`；实例获取：`org.mapstruct.factory.Mappers`

## 2. 构建前提（改 pom 前必读）

`maven-compiler-plugin` 的 `annotationProcessorPaths` 必须**并列三项且顺序如下**：

```xml
<annotationProcessorPaths>
  <path><groupId>org.projectlombok</groupId><artifactId>lombok</artifactId><version>${lombok.version}</version></path>
  <path><groupId>org.projectlombok</groupId><artifactId>lombok-mapstruct-binding</artifactId><version>0.2.0</version></path>
  <path><groupId>org.mapstruct</groupId><artifactId>mapstruct-processor</artifactId><version>${mapstruct.version}</version></path>
</annotationProcessorPaths>
```

一旦声明 `annotationProcessorPaths`，classpath 上自动发现的处理器就失效：**漏掉 lombok 会编译通过但生成空映射（字段全 null）**，是最难发现的坑。

## 3. 核心约定：内嵌私有 Mapper + 普通工厂方法

映射器作为 `@Mapper` 嵌套接口声明在「拥有该映射的类型」内部，对外只暴露普通方法，外部感知不到 MapStruct。

```java
public void applyTo(User target) { Mapper.INSTANCE.applyTo(this, target); }

@org.mapstruct.Mapper
interface Mapper {
    Mapper INSTANCE = Mappers.getMapper(Mapper.class);
    void applyTo(UpdateDto dto, @MappingTarget User entity);
}
```

三条硬约束：

1. **嵌套接口名固定 `Mapper`**，但文件里**不要** `import org.mapstruct.Mapper;`——单类型导入会遮蔽同名嵌套类型，导致 `Mapper.INSTANCE` 被解析成注解。注解写全限定 `@org.mapstruct.Mapper(...)`。
2. 嵌套接口**只能是包级私有**（不能 `private`）：生成类是同包顶层类 `Outer$Inner$MapperImpl`，private 不可见。
3. `Mappers.getMapper` **没有缓存**（每次 `newInstance`），必须用 `INSTANCE` 静态字段缓存。

## 4. 方向归属（与 .NET 一致）

| 场景 | 归属 | 对外契约 | 策略 |
|---|---|---|---|
| 实体 → VO（出参） | VO | `public static XxxVo from(Entity e)` | 目标全映射：`unmappedTargetPolicy = ERROR` |
| DTO → 实体（新建） | DTO | `public Entity toEntity()` | 源全消费：`unmappedSourcePolicy = ERROR` |
| DTO → 实体（更新已有） | DTO | `public void applyTo(Entity e)` | 默认策略：**null 覆盖**（可清空字段，对齐 .NET Mapperly）；`id` / `code` 等不可改字段逐个 `@Mapping(ignore = true)`；`status` / `sort` / 枚举等"null 表示不改"的字段在 `applyTo` 里手动判空后回填（对齐 .NET 的 `if (x.HasValue)` 写法） |

## 5. 与 Riok.Mapperly 对照

| Mapperly | MapStruct |
|---|---|
| `[Mapper] private static partial class Mapper` | `@Mapper interface Mapper`（包级私有） |
| `RequiredMappingStrategy.Target` | `unmappedTargetPolicy = ReportingPolicy.ERROR` |
| `RequiredMappingStrategy.Source` | `unmappedSourcePolicy = ReportingPolicy.ERROR` |
| `[MapProperty(a, b)]` | `@Mapping(source = "a", target = "b")` |
| `[MapProperty(..., Use = nameof(M))]` | `@Mapping(..., qualifiedByName = "m")` + `default` 方法 |
| `[MapperIgnoreSource(X)]` | `@BeanMapping(ignoreUnmappedSourceProperties = { "x" })` |
| `[MapperIgnoreTarget(X)]` | `@Mapping(target = "x", ignore = true)` |
| `Mapper.Apply(dto, entity)` | `void applyTo(dto, @MappingTarget Entity e)` |
| `[Mapper(UseDeepCloning = true)]` | 同类型 `Entity copy(Entity s)`（默认逐字段新建） |

**注意**：`required source` 策略下，`@Mapping(target = "id", ignore = true)` 会让源 `id` 变成「未消费」，必须在 `@BeanMapping(ignoreUnmappedSourceProperties = {...})` 里一并列出。

## 6. 实体复制（ICopyable 规范）

每个实体**自实现** `Copyable<T>`（对齐 .NET `ICopyable<T>`），禁止在基类统一实现：

```java
public class User extends BaseEntity implements Copyable<User> {

    @Override
    public User copy() { return CopyMapper.INSTANCE.copy(this); }

    @Mapper
    interface CopyMapper {
        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);
        User copy(User source);
    }
}
```

版本化更新必须改副本（`Scd2Template` 的 `update(old, next)` 会拒绝 `old == next`）：

```java
var old = repository.findById(id);
var next = old.copy();
next.setStatus(Status.DISABLED);   // 或 dto.applyTo(next)
scd2.update(old, next);
```

## 7. 常见坑

- **`unmappedTargetPolicy = ERROR` 会逼出业务回填字段**：join 出来的 `deptName`、`parentName`、`statusName`、`url` 等一律 `@Mapping(target = ..., ignore = true)`，由业务方法回填。这是有意为之，别为省事改成 WARN。
- **`Boolean isAdmin` 不要改成 `boolean isAdmin`**：Lombok 对 primitive 生成 `isAdmin()`，属性名会变成 `admin`，MapStruct 编译期能报错，但 **Jackson 的 JSON 字段名会悄悄变成 `admin`**（前端就坏了）。
- **链式 setter**：`@Accessors(chain = true)` 的 setter 返回 `this`，MapStruct 已支持（本仓库全量验证通过）。
- **同名字段类型不同**：如 `Post.level`（枚举）→ `PostVo.level`（String 值），必须 `ignore` 后由业务用 `getValue()` 回填，避免被按 `name()` 隐式转换。
- **生成代码不提交**：`target/generated-sources/annotations/` 由构建生成。

## 8. 检查清单

- [ ] 映射方法声明在 VO/DTO 内，对外是 `from` / `toEntity` / `applyTo`
- [ ] 出参 `unmappedTargetPolicy = ERROR`，入参 `unmappedSourcePolicy = ERROR`
- [ ] 业务回填字段逐个 `@Mapping(ignore = true)`
- [ ] 没有 `import org.mapstruct.Mapper;`（用全限定注解）
- [ ] 新增实体实现 `Copyable<T>` + 内嵌 `CopyMapper`
- [ ] 更新走 `old.copy()` → 改副本 → `scd2.update(old, next)`

## 9. 部门更新范式（业务主键不可改）

与 .NET 一致：**限制写在 DTO 的映射配置里，不写在 Service 里**。

```java
// DepartmentManageDto.SaveDto
@org.mapstruct.BeanMapping(ignoreUnmappedSourceProperties = {
        "id", "code", "parentCode", "ancestors", "posts" })
@org.mapstruct.Mapping(target = "code", ignore = true)          // 业务主键不可改
@org.mapstruct.Mapping(target = "parentCode", ignore = true)    // 由 changeParent 处理
@org.mapstruct.Mapping(target = "ancestors", ignore = true)     // 派生字段
void applyTo(SaveDto dto, @MappingTarget Department entity);
```

```java
// DepartmentAppService.updateDepartment
var next = existing.copy();
next.changeParent(parentDept);   // 领域方法：校验"不能设自身/子孙" + 派生 ancestors
departmentDTO.applyTo(next);     // 通用映射（null 覆盖 = 可清空字段）
scd2.update(existing, next);
```

领域行为在实体上（对齐 .NET）：`changeParent(parent)`、`changeStatus(status)`（主组织不能禁用）、`markMasterOrg(bool)`。
**注意**：`changeStatus` 是方法名而不是覆盖 Lombok 的 `setStatus`——映射路径走普通 setter，不触发业务校验，避免 `applyTo` 意外抛错。

## 10. 删除语义（与 .NET `SoftDelete()` 一致）

删除 = **逻辑删除当前行 + 刷新 `update_time`**，不关旧、不产生新版本行：

```sql
UPDATE sys_xxx SET deleted = 1, update_time = ? WHERE id = ?
```

- 由 `BaseRepositoryImpl.delete / deleteById` 统一实现，业务层只调 `repository.delete(entity)` 或 `deleteById(id)`
- 不要写成「先 `scd2.update` 再 `delete`」——那样删掉的是已关闭的旧行，新版本行仍存活
- **旧 id 自动回退**：更新一次后物理 `id` 会变，`findById(旧id)` 会按 `uid` 回到当前有效版本（对齐 .NET `RepositoryBase.GetByIdAsync`）。因此删除/更新必须用 `findById` 返回实体的 `getId()`，不要直接用入参 id，否则会出现"0 行受影响但返回成功"


