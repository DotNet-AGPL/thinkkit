---
description: Use when the AI agent generates Java code. includes for：Java 代码规范 - 命名规范、枚举规范、变量声明、Mapper 接口规范、Controller 规范
alwaysApply: true
---

# Java 代码规范

## 命名规范

| 类型 | 规范 | 示例 |
|------|------|------|
| 方法名 | 小驼峰，纯ASCII | `getUserInfo` |
| 类名 | 大驼峰 | `UserService` |
| 常量 | 全大写+下划线 | `MAX_RETRY` |
| 包名 | 全小写 | `com.thinkkit.sysModule.sysNotice` |

## 枚举规范

所有枚举必须实现 `IEnum<T>` 接口（MyBatis-Plus 自动处理数据库转换）：

```java
public enum YesNoEnum implements IEnum<Integer> {
    YES(1, "是"), NO(0, "否");

    private final Integer value;
    private final String desc;

    YesNoEnum(Integer value, String desc) { this.value = value; this.desc = desc; }

    @Override 
    @JsonValue
    public Integer getValue() { return value; }
}
```

**关键点**：
- 实现 `IEnum<T>` 接口，T 为数据库存储类型（Integer 或 String）
- 字段名使用 `value`（对应 `getValue()`）
- 添加 `@JsonValue` 注解确保 JSON 序列化使用 value 值
- 无需添加 `@EnumValue` 注解，MyBatis-Plus 自动识别 `IEnum`

## 变量声明

**JDK 10+ 支持 var 关键字进行局部变量类型推断**，本项目推荐优先使用 var 声明变量：

```java
// ✅ 推荐：使用 var
var user = userService.getById(id);
var list = new ArrayList<String>();
var result = calculate();

// ✅ 推荐：链式调用
var page = userMapper.selectPage(new Page<>(1, 10), wrapper);

// ❌ 不推荐：冗余的类型声明
String user = userService.getById(id);
List<String> list = new ArrayList<String>();
```

**使用原则**：
- **优先使用**：右侧类型明确的局部变量
- **适用场景**：方法返回值、构造对象、集合遍历等
- **null 变量**：需要显式类型转换

```java
// ✅ 适用 var 的场景
var user = userService.getById(id);
var newUser = new User();
var map = new HashMap<String, Object>();
var page = userMapper.selectPage(new Page<>(1, 10), wrapper);
for (var item : list) { }
var users = getUsers();                    // 方法返回类型明确
var objs = getUsers().stream()             // 方法返回类型明确
var count = 0;                             // 推断为 int
var amount = 0L;                          // 明确为 long
var pi = 3.14;                            // 推断为 double

// ✅ T 泛型声明（右侧省略泛型时需保留左侧类型）
T<T1> obj = new T<>();
// 改为：
var obj = new T<T1>();

// ✅ 带构造参数的泛型 new 模式
T<T1> obj = new T<>(1, 10);
// 改为：
var obj = new T<T1>(1, 10);

// ✅ null 变量需要类型转换
var user = (User) null;
var result = (List<String>) null;
var config = (Map<String, Object>) null;

// ✅ 三元表达式 + 无泛型方法：使用类型见证（Type Witness）
var columnNames = columns != null
        ? columns.stream().map(Column::getColumnName).toList()
        : List.<String>of();                   // 类型见证确保 var 推断为 List<String>

var values = valuesList != null
        ? (List<Expression>) valuesList.getExpressions()
        : List.<Expression>of();               // 类型见证确保 var 推断为 List<Expression>
```

## MybatisPlus-Mapper 接口规范

**推荐使用接口 default 方法 + MPJLambdaWrapper 实现自定义 SQL，完全替代 XML**：

```java
@Mapper
public interface UserMapper extends MPJBaseMapper<User> {

    // 单表查询
    default User selectByUsercode(String usercode) {
        return selectOne(new MPJLambdaWrapper<User>()
                .eq(User::getUsercode, usercode)
                .eq(User::getDeleted, false));
    }

    // 连表查询
    default List<UserVO> selectUserListWithDepartment() {
        var wrapper = new MPJLambdaWrapper<User>()
            .selectAll(User.class)
            .selectAs(Department::getName, UserVO::getDepartmentName)
            .leftJoin(Department.class, Department::getId, User::getDepartmentId)
            .eq(User::getDeleted, false)
            .orderByAsc(User::getId);
        
        return selectJoinList(UserVO.class, wrapper);
    }

    // 更新 - 使用 LambdaUpdateWrapper（项目规范）
    default int updateLastLoginInfo(Long userId, LocalDateTime loginTime, String loginIp) {
        return update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getLastLoginTime, loginTime)
                .set(User::getLastLoginIp, loginIp));
    }
}
```

**基类选择**：
- `MPJBaseMapper<T>` - 支持单表 + 连表查询
- `MPJBaseServiceImpl<M, T>` - 支持 IService 所有方法

**原理**：`default` 方法中 `this` 指向 MyBatis 代理对象，可直接调用 `selectOne()`、`selectJoinList()`、`update()` 等方法。

**优势**：类型安全 ✅ | 零 SQL ✅ | 零 XML ✅

**Mapper 方法速查表**：

| 方法 | 说明 |
|------|------|
| `selectOne(wrapper)` | 单表单条 |
| `selectList(wrapper)` | 单表列表 |
| `selectCount(wrapper)` | 统计数量 |
| `selectPage(page, wrapper)` | 单表分页 |
| `selectMaps(wrapper)` | 返回 `List<Map<String, Object>>`（聚合查询用） |
| `selectObjs(wrapper)` | 返回单列值列表 |
| `selectJoinList(voClass, wrapper)` | 连表列表 |
| `selectJoinPage(page, voClass, wrapper)` | 连表分页 |
| `selectJoinOne(voClass, wrapper)` | 连表单条 |

**聚合方法（需配合 `selectMaps()` 使用）**：

| 方法 | 说明 |
|------|------|
| `.selectSum(Entity::getField, "alias")` | 求和 |
| `.selectAvg(Entity::getField, "alias")` | 平均值 |
| `.selectCount(Entity::getField, "alias")` | 计数 |
| `.selectMax(Entity::getField, "alias")` | 最大值 |
| `.selectMin(Entity::getField, "alias")` | 最小值 |

**常用 Wrapper 方法**：
- MPJLambdaWrapper: `.eq()` / `.ne()` / `.like()` / `.in()` / `.and()` / `.or()` / `.orderByAsc()` / `.orderByDesc()` / `.selectAll()` / `.selectAs()` / `.leftJoin()` / `.innerJoin()` / `.selectJoinList()` / `.selectJoinPage()`
- LambdaUpdateWrapper: `.eq()` / `.ne()` / `.like()` / `.in()` / `.set()` / `.setSql()`

**Wrapper 使用场景区分**：

| 场景 | 使用 Wrapper | 说明 |
|------|-------------|------|
| 数据查询（单表/连表） | `MPJLambdaWrapper` | 支持 select、join、分页等查询操作 |
| 数据更新（UPDATE） | `LambdaUpdateWrapper` | 支持 set、eq、in 等更新操作 |
| 数据删除（DELETE） | `MPJLambdaWrapper` | 统一使用 `MPJLambdaWrapper`，保持代码风格一致 |

**删除操作示例**：
```java
// 单条删除
delete(new MPJLambdaWrapper<User>().eq(User::getId, id));

// 条件删除
delete(new MPJLambdaWrapper<User>().eq(User::getStatus, 0));
```

## Controller 规范

**@RestController 的 @RequestMapping 必须显式配置 action 名称**：

```java
// ✅ 正确：显式配置 action
@RestController
@RequestMapping("/user")
public class UserController {

    @GetMapping("/page")           // 分页
    public Result<Page<User>> page() { }

    @GetMapping("/get")            // 详情
    public Result<User> get(@RequestParam Long id) { }

    @PostMapping("/create")       // 新增
    public Result<User> create() { }

    @PutMapping("/update")        // 更新
    public Result<User> update() { }

    @DeleteMapping("/delete")     // 删除
    public Result<Void> delete() { }
}

// ❌ 错误：未显式配置 action
@GetMapping                      // 错误
public Result<User> get() { }
```

**规范说明**：
- `/user` 是资源路径（Controller级别），对应表或业务实体
- `/page`、`/get`、`/create` 等是 action 名称（方法级别）
- 完整路径 = context-path + requestMapping + action，例如：`/api/user/page`
- context-path 在 `application.yml` 中统一配置（`/api`）
- Controller 的 requestMapping 只写相对路径（如 `/user`），无需重复加 `/api`

## 代码原则

| 原则 | 说明 |
|------|------|
| 代码维护性 > 代码性能 | 优先代码可读性，不过度优化 |
| 实用 > 性能 | API 简洁优先（如 Hutool JSON） |
| 多数据库兼容 | 不出现 SQL 字符串，支持动态切换 |

## Service 规范

**依赖注入规范**：
- Service 可以引入 Mapper，不允许引入其他 Service
- 原因：避免循环依赖，保持代码职责清晰

```java
// ✅ 正确：引入 Mapper
private final UserMapper userMapper;
private final RoleMapper roleMapper;

// ❌ 错误：引入其他 Service
private final UserService userService;  // 不允许
```

**返回值规范**：
- 方法返回值禁止使用 `java.util.Map` 返回业务数据
- 使用具体类（VO、DTO）替代，确保类型安全

```java
// ✅ 正确：使用具体类
public Result<UserVO> getUserInfo(Long id) { }
public Result<List<RoleDTO>> getRolesByUserId(Long userId) { }

// ❌ 错误：使用 Map（面向字符串编程）
public Map<String, Object> getUserInfo(Long id) { }
```

## DTO/VO设计规范

### 核心架构原则

**原则1：DTO/VO无跨模块共享需求**

- **驱动原因**：业务差异化，每个模块有专属需求
- **实施方式**：每个模块创建专属VO类型
- **命名规则**：使用模块名前缀（如Appointment、Patient、Medical）

**示例对比**：
```java
// ❌ 错误：跨模块共享VO
OrderOptionVO // 被Appointment和Order模块共同使用

// ✅ 正确：模块专属VO
AppointmentOrderOptionVO // Appointment模块专属
OrderOptionVO            // Order模块专属（保留）
```

**原则2：实体枚举可跨模块复用**

- **驱动原因**：领域概念统一，避免定义重复
- **实施方式**：VO类型可引用实体枚举
- **自动映射**：BeanUtils.copyProperties自动复制枚举字段

**示例**：
```java
// ✅ 正确：保留实体枚举引用
public class AppointmentReviewVO {
    private AppointmentStatus appointmentStatus; // 使用实体枚举
}

// ❌ 错误：使用String替代枚举（丢失领域概念）
public class AppointmentReviewVO {
    private String appointmentStatus; // 类型不安全
}
```

### 命名规范

**模块专属类型命名**：

| 模块 | 前缀 | 示例 |
|------|------|------|
| Appointment | Appointment | AppointmentOrderOptionVO |
| Patient | Patient | PatientHealthRecordVO |
| Medical | Medical | MedicalEscortTaskVO |

### Controller接口统一规范

**适用场景**：单一页面使用的接口

**实施原则**：
- 专供页面接口统一到单一Controller
- Service层聚合Mapper调用，避免跨Service依赖
- 路径统一，便于前端调用

**示例**：
```java
// ❌ 错误：接口分散在多个Controller
OrderController.getOrderOptions()
OrderServiceItemController.getServiceItemOptions()

// ✅ 正确：统一到AppointmentController
AppointmentController.getOrderOptions()
AppointmentController.getServiceItemOptions()
```

### Service层Mapper聚合规范

**原则**：Service可以直接注入其他模块Mapper

```java
// ✅ 正确：Service注入Mapper聚合数据
public class AppointmentService {
    private final OrderMapper orderMapper;
    private final OrderServiceItemMapper serviceItemMapper;
    private final MedicalOrganizationMapper medicalOrganizationMapper;
}

// ❌ 错误：Service调用其他Service（循环依赖风险）
public class AppointmentService {
    private final OrderService orderService; // 不推荐
}
```

## 数据库操作规范

**项目要求后续可以无痛切换数据库，因此：**

1. **禁止手写SQL**：不能出现 `@Select`、`@Insert`、`@Update`、`@Delete` 等注解写死的 SQL
2. **使用 ORM**：只能使用 MyBatis-Plus、MyBatis-Plus-Join 等 ORM 框架
3. **Wrapper 使用规范**：
   - 数据查询：统一使用 `MPJLambdaWrapper` 类型安全写法
   - 数据更新：统一使用 `LambdaUpdateWrapper` 类型安全写法
   - 数据删除：可使用 `LambdaQueryWrapper` 或 `MPJLambdaWrapper`

**例外**：仅当 MyBatis-Plus 无法实现特定查询时，可临时手写 SQL 并标注 `// TODO: 说明原因`

**替代方案**：

| 原方案 | 正确替代 |
|--------|----------|
| `SELECT MAX(version)` | `Page(1,1)` + `searchCount=false` 分页 |
| 复杂联表查询 | MyBatis-Plus-Join |

**分页优化**：使用分页获取单条记录时，禁用 count 查询：

```java
// ✅ 正确：禁用 count 查询
var records = selectPage(new Page<>(1, 1, false), wrapper).getRecords();

// ❌ 错误：默认会查询 count
var records = selectPage(new Page<>(1, 1), wrapper).getRecords();
```

**连表查询**：使用 `MPJLambdaWrapper` 实现复杂联表查询：

```java
// 左连接查询
default List<UserVO> selectUserListWithDepartment() {
    var wrapper = new MPJLambdaWrapper<User>()
        .selectAll(User.class)                                    // 查询主表所有字段
        .selectAs(Department::getName, UserVO::getDeptName)      // 别名映射
        .selectAs(Position::getTitle, UserVO::getPositionTitle)
        .leftJoin(Department.class, Department::getId, User::getDepartmentId)
        .leftJoin(Position.class, Position::getId, User::getPositionId)
        .eq(User::getDeleted, false)
        .orderByDesc(User::getId);
    
    return selectJoinList(UserVO.class, wrapper);
}

// 分页查询
default IPage<UserVO> selectUserPageWithDepartment(Page<UserVO> page) {
    var wrapper = new MPJLambdaWrapper<User>()
        .selectAll(User.class)
        .selectAs(Department::getName, UserVO::getDeptName)
        .leftJoin(Department.class, Department::getId, User::getDepartmentId)
        .eq(User::getDeleted, false);
    
    return selectJoinPage(page, UserVO.class, wrapper);
}

// 子查询示例
default List<UserVO> selectUsersWithRole() {
    var wrapper = new MPJLambdaWrapper<User>()
        .selectAll(User.class)
        .selectAs(Role::getName, UserVO::getRoleName)
        .innerJoin(RoleMember.class, RoleMember::getMemberCode, User::getCode)
        .innerJoin(Role.class, Role::getCode, RoleMember::getRoleCode)
        .eq(User::getDeleted, false)
        .in(User::getId, Arrays.asList(1L, 2L, 3L));
    
    return selectJoinList(UserVO.class, wrapper);
}
```

**常用联表方法**：
- `.leftJoin(entity, on1, on2)` - 左连接
- `.rightJoin(entity, on1, on2)` - 右连接
- `.innerJoin(entity, on1, on2)` - 内连接
- `.selectAll(Class)` - 查询主表所有字段
- `.selectAs(Entity::getField, VO::getField)` - 字段别名映射
- `.selectJoinList(Class, wrapper)` - 连表查询返回列表
- `.selectJoinPage(Page, Class, wrapper)` - 连表分页查询

**连表查询注意事项**：

1. **DISTINCT 自动处理**：当 `select()` 仅选择单个字段时，框架自动添加 `DISTINCT`
   ```java
   // 自动生成 SELECT DISTINCT role_code FROM ...
   wrapper.select(RoleMember::getRoleCode);
   ```

2. **`selectAll()` 快速查询**：查询实体全部字段时使用 `selectAll(Entity.class)`，避免逐字段 select
   ```java
   var wrapper = new MPJLambdaWrapper<Role>()
       .selectAll(Role.class)
       .leftJoin(RoleMember.class, RoleMember::getRoleCode, Role::getCode);
   ```

3. **返回 VO 统一使用 `selectAs()`**：连表查询返回 VO 时，所有字段都采用 `selectAs(Entity::getField, VO::getField)` 写法
   ```java
   // ✅ 推荐：统一 selectAs
   var wrapper = new MPJLambdaWrapper<User>()
       .selectAs(User::getId, UserVO::getId)
       .selectAs(User::getUsername, UserVO::getUsername)
       .selectAs(Department::getName, UserVO::getDeptName);
   
   // ❌ 不推荐：混合使用
   var wrapper = new MPJLambdaWrapper<User>()
       .select(User::getId, User::getUsername)
       .selectAs(Department::getName, UserVO::getDeptName);
   ```

4. **VO 类非数据库字段标注**：使用 `@TableField(exist = false)` 标注
   ```java
    @TableField(exist = false)
    private String departmentName;
    ```

**动态条件与嵌套**：

```java
// condition 参数（条件为 true 时才生效）
.like(keyword != null, Entity::getName, keyword)
.eq(status != null, Entity::getStatus, status)

// AND 嵌套
.and(w -> w.eq(Entity::getStatus, 1).like(Entity::getName, "张"))

// OR 嵌套
.or(w -> w.eq(Entity::getType, 1).or().eq(Entity::getType, 2))
```

**一对多查询模式**：先查主表，循环查子表：

```java
var parents = parentMapper.selectList(wrapper);
for (var parent : parents) {
    var children = childMapper.selectList(
        new MPJLambdaWrapper<Child>().eq(Child::getParentCode, parent.getCode()));
    parent.setChildren(children);
}
```

**分组聚合查询**：使用 `MPJLambdaWrapper` 实现分组聚合，每个分组取最新一条：

```java
// 基础模式：每个 key 只返回版本号最大的记录
default List<WorkflowDefinition> selectLatestVersions() {
    // 第一步：按 key 查询最大版本号
    var keyVersionWrapper = new MPJLambdaWrapper<WorkflowDefinition>()
        .selectAs(WorkflowDefinition::getKey, "key")
        .selectMax(WorkflowDefinition::getVersion, "maxVersion")
        .eq(WorkflowDefinition::getDeleted, 0)
        .groupBy(WorkflowDefinition::getKey);

    var keyVersionList = selectMaps(keyVersionWrapper).stream()
        .collect(Collectors.groupingBy(k -> MapUtils.getString(k, "maxVersion")));

    // 第二步：按版本号批量获取数据
    var result = new ArrayList<WorkflowDefinition>();
    for (var maxVersion : keyVersionList.keySet()) {
        var keys = keyVersionList.get(maxVersion).stream()
            .map(m -> MapUtils.getString(m, "key"))
            .collect(Collectors.toList());

        var wrapper = new MPJLambdaWrapper<WorkflowDefinition>()
            .eq(WorkflowDefinition::getVersion, maxVersion)
            .in(WorkflowDefinition::getKey, keys);
        result.addAll(selectList(wrapper));
    }
    return result;
}

// 统计模式：分组聚合统计
default Map<Long, Long> countUsersByDepartment() {
    var wrapper = new MPJLambdaWrapper<User>()
        .selectAs(User::getDepartmentId, "departmentId")
        .selectCount(User::getId, "count")
        .eq(User::getDeleted, 0)
        .groupBy(User::getDepartmentId);

    return selectMaps(wrapper).stream()
        .collect(Collectors.toMap(
            m -> MapUtils.getLong(m, "departmentId"),
            m -> MapUtils.getLong(m, "count")
        ));
}
```

**变体**：带过滤条件时，只需在第一步前增加过滤获取 key 列表，然后用 `in` 过滤：

```java
// 带关键字过滤：先过滤获取 key 列表，再执行基础模式
var filteredKeys = selectList(new MPJLambdaWrapper<WorkflowDefinition>()
    .select(WorkflowDefinition::getKey)
    .eq(WorkflowDefinition::getDeleted, 0)
    .and(w -> w.like(WorkflowDefinition::getName, keyword)
        .or().like(WorkflowDefinition::getKey, keyword)))
    .stream().map(WorkflowDefinition::getKey).distinct().collect(Collectors.toList());

// 基础模式中第一步的 wrapper 增加 .in(WorkflowDefinition::getKey, filteredKeys)
```

**常用聚合方法**：
- `.selectMax(Entity::getField, "alias")` - 最大值
- `.selectMin(Entity::getField, "alias")` - 最小值
- `.selectSum(Entity::getField, "alias")` - 求和
- `.selectAvg(Entity::getField, "alias")` - 平均值
- `.selectCount(Entity::getField, "alias")` - 计数
- `.groupBy(Entity::getField)` - 分组

**selectMaps 结果提取规范**：

聚合方法（selectSum/selectAvg/selectCount/selectMax/selectMin）统一通过 `selectMaps()` 返回 `List<Map<String, Object>>`，需使用 `CollectionUtils` 判空 + null 检查 / `MapUtils` 默认值提取，避免 NPE。

```java
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;

// selectSum — BigDecimal 用 null 检查兜底
default BigDecimal sumAmount(String code) {
    var maps = selectMaps(new MPJLambdaWrapper<Entity>()
            .selectSum(Entity::getAmount, "total")
            .eq(Entity::getCode, code));
    return CollectionUtils.isNotEmpty(maps) && maps.get(0).get("total") != null
            ? (BigDecimal) maps.get(0).get("total") : BigDecimal.ZERO;
}

// selectAvg — Double 用 MapUtils.getDouble 兜底 0.0
default Double avgRating(String code) {
    var maps = selectMaps(new MPJLambdaWrapper<Entity>()
            .selectAvg(Entity::getRating, "avgRating")
            .eq(Entity::getCode, code));
    return CollectionUtils.isNotEmpty(maps)
            ? MapUtils.getDouble(maps.get(0), "avgRating", 0.0) : 0.0;
}

// selectCount — Long 用 MapUtils.getLong 兜底 0L
default Long countByStatus(String status) {
    var maps = selectMaps(new MPJLambdaWrapper<Entity>()
            .selectCount(Entity::getId, "cnt")
            .eq(Entity::getStatus, status));
    return CollectionUtils.isNotEmpty(maps)
            ? MapUtils.getLong(maps.get(0), "cnt", 0L) : 0L;
}
```

## 数据保存对比差异最佳实践

**场景**：前端提交完整数据（如配置表单），需要与数据库已有数据对比，仅对差异项进行增删改操作。

**思路**：
1. 查询数据库已有数据
2. 将数据库数据转换为 Map（key 为唯一标识）
3. 将前端数据转换为 Map
4. 对比找出：新增、删除、更新项
5. 仅对差异项执行数据库操作

**适用场景**：
- 配置类数据的保存（如操作配置、行转列配置）
- 多选项关联数据（如角色-菜单、用户-角色）
- 需要保留未变更数据的场景

**示例**：列权限保存（行权限 + 列权限）

```java
// 1. 查询数据库已有列权限
var existingColumnPerms = columnPermissionMapper.selectByRoleIdAndTable(roleId, targetTable);
var existingMap = new HashMap<String, DataColumnPermission>();
for (var existing : existingColumnPerms) {
    existingMap.put(existing.getColumnName(), existing);
}

// 2. 将前端数据转换为 Map
var requestMap = new HashMap<String, ColumnPermissionItem>();
for (var item : request.getColumnPermissions()) {
    requestMap.put(item.getColumnName(), item);
}

// 3. 删除：数据库有但前端没有的（软删除）
for (var entry : existingMap.entrySet()) {
    if (!requestMap.containsKey(entry.getKey())) {
        columnPermissionMapper.update(null, new LambdaUpdateWrapper<DataColumnPermission>()
            .eq(DataColumnPermission::getId, entry.getValue().getId())
            .set(DataColumnPermission::getDeleted, true));
    }
}

// 4. 新增：前端有但数据库没有的
for (var entry : requestMap.entrySet()) {
    if (!existingMap.containsKey(entry.getKey())) {
        var columnPermission = new DataColumnPermission();
        columnPermission.setColumnName(entry.getValue().getColumnName());
        columnPermissionMapper.insert(columnPermission);
    }
}

// 5. 更新：两者都有且值变化的
for (var entry : requestMap.entrySet()) {
    if (existingMap.containsKey(entry.getKey())) {
        var existing = existingMap.get(entry.getKey());
        var newValue = entry.getValue().getColumnRuleType();
        if (!newValue.equals(existing.getColumnRuleType())) {
            existing.setColumnRuleType(newValue);
            columnPermissionMapper.updateById(existing);
        }
    }
}
```

**优势**：
- 减少不必要的全量删除再插入
- 保留未变更数据，减少数据库压力和日志噪音
- 便于问题追踪和数据恢复

## 后端校验规范

**核心原则**：前端校验不可信，后端必须独立校验，防止用户绕过前端直接调用接口。

**常用校验方法**：

1. **集合判空**：使用 `CollectionUtils.isEmpty()` 而非 `!= null && !isEmpty()`
   ```java
   // ✅ 推荐
   if (CollectionUtils.isEmpty(list)) {
       return;
   }
   
   // ❌ 不推荐
   if (list != null && !list.isEmpty()) {
       // ...
   }
   ```

2. **删除操作前置校验**：删除前检查是否存在关联数据
   ```java
   // 删除表配置前，检查是否有权限配置
   var rowRules = ruleMapper.selectByTargetTable(tableName);
   var columnRules = columnPermissionMapper.selectByTargetTable(tableName);
   
   if (!CollectionUtils.isEmpty(rowRules) || !CollectionUtils.isEmpty(columnRules)) {
       throw new IllegalArgumentException("该表存在权限配置，请先清除后再删除");
   }
   ```

3. **唯一性校验**：新增/更新时检查唯一性约束

## 缓存使用规范

**项目已集成 Spring Cache + Caffeine**，使用前需了解以下规范。

### 配置说明

配置文件 `application.yml`：

```yaml
spring:
  cache:
    # 缓存过期时间（秒），默认60秒
    expire-seconds: 60
    # 缓存最大权重（字节），默认100MB
    maximum-weight: 104857600
```

**权重计算器**：
- Collection 类型：按元素数量计权重
- String 类型：按字符长度计权重
- 其他类型：默认权重 1

### 缓存注解

| 注解 | 用途 |
|------|------|
| `@Cacheable` | 缓存方法返回值，相同参数直接返回缓存 |
| `@CacheEvict` | 清除缓存 |
| `@CachePut` | 更新缓存（每次执行后更新） |

### 使用示例

```java
// ✅ 缓存查询结果
@Cacheable
public List<Long> selectRolIdsByUserId(Long userId) {
    // 首次调用执行方法，结果存入缓存
    // 相同参数后续调用直接返回缓存
    return roleMapper.selectRoleIdsByUserId(userId);
}

// ✅ 缓存清除：删除/更新后清除缓存
@CacheEvict(value = "userRoleIds", key = "#userId")
public void updateUserRole(Long userId, List<Long> roleIds) {
    // 执行更新逻辑后，缓存被清除
}

// ✅ 缓存更新：每次执行后更新缓存
@CachePut
public User getUserCache(Long userId) {
    return userMapper.selectById(userId);
}
```

### Key 生成规则

项目已配置自定义 KeyGenerator，格式为：

```
类全名:方法名:[参数列表]
```

例如：`com.thinkkit.sysModule.sysNotice.application.NoticeAppService:getDetailByCode:NOTICE20260101120000001`

> 当前项目尚未使用 `@Cacheable`（`CacheConfig` 已就绪），启用时按上面格式生成 key 即可。

**无需手动指定 key**，直接使用 `@Cacheable` 即可。

### 注意事项

1. **缓存一致性**：数据变更时必须使用 `@CacheEvict` 清除缓存，否则会返回过期数据
2. **参数要求**：缓存 key 基于方法参数，确保参数实现了合理的 `toString()`
3. **空值缓存**：默认不缓存 null 值，如需缓存可配置 `cacheNullValues(true)`
4. **适用场景**：适合读多写少、查询频繁且结果相对稳定的数据

### @CacheEvict 使用场景

| 场景 | 示例 |
|------|------|
| **数据删除** | 删除用户时清除用户缓存 |
| **数据更新** | 修改用户角色后清除角色缓存 |
| **批量操作** | 批量分配角色后清除所有相关用户缓存 |
| **主动刷新** | 定时任务更新配置后清除配置缓存 |

```java
// 单条清除
@CacheEvict(key = "#userId")
public void updateUser(User user) { }

// 清除所有
@CacheEvict(allEntries = true)
public void clearAllUserCache() { }

// 条件清除
@CacheEvict(key = "#userId", condition = "#result != null")
public User updateUser(User user) { }
```

## Mapper 数据更新方式

**本项目需支持多数据库切换，禁止出现任何 SQL 字符串**

### 推荐：纯链式 API（完全兼容多数据库）

```java
default int incrementRetry(Long id) {
    var obj = this.selectById(id);
    if (obj == null) {
        return 0;
    }
    obj.setRetryCount(obj.getRetryCount() + 1);
    return this.updateById(obj);
}
```

### 不推荐：以下方式无法兼容多数据库

| 方式 | 问题 |
|------|------|
| `@Select` 注解 + SQL | SQL 与特定数据库绑定 |
| `@Insert` 注解 + SQL | SQL 与特定数据库绑定 |
| `@Update` 注解 + SQL | SQL 与特定数据库绑定 |
| `@Delete` 注解 + SQL | SQL 与特定数据库绑定 |
| `@SelectProvider` / `@InsertProvider` 等 | SQL 与特定数据库绑定 |
| `setSql()` 方法 | SQL 与特定数据库绑定 |
| XML 文件 | SQL 与特定数据库绑定 |

> 注：`@Results`、`@ResultMap`、`@Param`、`@Options` 等映射注解不涉及 SQL，可以正常使用。

**原则**：完全使用 MyBatis-Plus 链式方法，接受适当性能损耗，换取多数据库兼容性

## 实体类字段注释规范

所有实体类、DTO、VO 字段必须使用以下格式：

```java
/**
 * 名称
 */
@Schema(description = "名称")
@TableField("name")
private String name;
```

**关键点**：
- 使用多行 Javadoc 注释格式（非单行 `/** xxx */`）
- 添加 `@Schema(description = "xxx")` 注解用于 Swagger 文档
- 实体类添加 `@EqualsAndHashCode(callSuper = true)` 注解
- `@Data` 注解在前，`@EqualsAndHashCode` 注解在后

### 实体类注解顺序

```java
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "xxx", autoResultMap = true)
public class EntityName extends BaseEntity {
```

**顺序规范**：
- `@Data` → `@EqualsAndHashCode(callSuper = true)` → `@TableName` → 类声明