# MyBatis-Plus & MyBatis-Plus-Join 详细参考

## 1. 依赖版本

```xml
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-boot-starter</artifactId>
    <version>3.5.16</version>
</dependency>
<dependency>
    <groupId>com.github.yulichang</groupId>
    <artifactId>mybatis-plus-join-boot-starter</artifactId>
    <version>1.5.6</version>
</dependency>
```

## 2. 项目基础类

### 基础 Mapper

```java
// MPJBaseMapper - 基础 Mapper 接口
public interface MPJBaseMapper<T> {}

// 使用方式
@Mapper
public interface UserMapper extends MPJBaseMapper<User> {}
```

### 基础 Service

```java
// MPJBaseServiceImpl - 基础 Service 实现
public class MPJBaseServiceImpl<M extends MPJBaseMapper<T>, T> extends MPJBaseServiceImpl<M, T> {}

// 使用方式
@Service
public class UserService extends MPJBaseServiceImpl<UserMapper, User> {}
```

## 3. MPJLambdaWrapper 详解

### 选择字段

```java
var wrapper = new MPJLambdaWrapper<User>();

// 选择主表所有字段
wrapper.selectAll(User.class);

// 选择指定字段
wrapper.select(User::getId, User::getUsername);

// 选择字段并起别名（映射到 VO）
wrapper.selectAs(User::getId, UserVO::getId);
wrapper.selectAs(User::getUsername, UserVO::getName);

// 选择关联表字段
wrapper.select(Order::getOrderNo);
wrapper.selectAs(Order::getTotalPrice, UserVO::getTotalAmount);
```

### 关联查询

```java
// 左连接
.leftJoin(Order.class, Order::getUserId, User::getId)

// 右连接
.rightJoin(Order.class, Order::getUserId, User::getId)

// 内连接
.innerJoin(Order.class, Order::getUserId, User::getId)

// 多表连接
.leftJoin(Order.class, Order::getUserId, User::getId)
.leftJoin(OrderItem.class, OrderItem::getOrderId, Order::getId)
```

### 条件构造

```java
// 基本条件
.eq("name", "张三")                    // =
.ne("status", 0)                      // <>
.like("name", "张")                   // LIKE %张%
.notLike("name", "张")                // NOT LIKE
.in("id", Arrays.asList(1,2,3))       // IN
.notIn("id", Arrays.asList(1,2,3))    // NOT IN
.isNull("email")                     // IS NULL
.isNotNull("email")                   // IS NOT NULL
.between("age", 18, 30)              // BETWEEN
.notBetween("age", 18, 30)           // NOT BETWEEN

// 链式条件
.eq(User::getStatus, 1)
.like(User::getName, "张")
.in(User::getId, List.of(1,2,3))
.orderByDesc(User::getCreateTime)
```

### 条件分支

```java
// 动态条件（condition 参数）
wrapper.like(keyword != null, User::getUsername, keyword)
       .eq(status != null, User::getStatus, status);

// AND 嵌套
.and(w -> w.eq(User::getStatus, 1).like(User::getName, "张"))

// OR 嵌套
.or(w -> w.eq(User::getType, 1).orEq(User::getType, 2))

// 组合
.and(w -> w.eq(User::getStatus, 1).and(q -> q.like(User::getName, "张").or().like(User::getEmail, "张")))
```

## 4. 分页查询

### 单表分页

```java
var page = new Page<>(1, 10);

var wrapper = new MPJLambdaWrapper<User>()
    .like(User::getUsername, "张")
    .orderByDesc(User::getCreateTime);

var result = userMapper.selectPage(page, wrapper);
```

### 连表分页

```java
var page = new Page<UserOrderVO>(1, 10);

var wrapper = new MPJLambdaWrapper<User>()
    .selectAs(User::getId, UserOrderVO::getUserId)
    .selectAs(User::getUsername, UserOrderVO::getUserName)
    .selectAs(Order::getOrderNo, UserOrderVO::getOrderNo)
    .leftJoin(Order.class, Order::getUserId, User::getId)
    .like(keyword != null, User::getUsername, keyword)
    .orderByDesc(User::getCreateTime);

var result = userMapper.selectJoinPage(page, UserOrderVO.class, wrapper);
```

## 5. 查询方法汇总

### Mapper 层方法

| 方法 | 说明 | 示例 |
|------|------|------|
| `selectById` | 根据 ID 查询 | `userMapper.selectById(1)` |
| `selectOne` | 查询单条 | `userMapper.selectOne(wrapper)` |
| `selectList` | 查询列表 | `userMapper.selectList(wrapper)` |
| `selectPage` | 单表分页 | `userMapper.selectPage(page, wrapper)` |
| `selectCount` | 统计数量 | `userMapper.selectCount(wrapper)` |
| `selectJoinList` | 连表列表 | `userMapper.selectJoinList(voClass, wrapper)` |
| `selectJoinPage` | 连表分页 | `userMapper.selectJoinPage(page, voClass, wrapper)` |
| `selectJoinOne` | 连表单条 | `userMapper.selectJoinOne(voClass, wrapper)` |
| `selectObjs` | 查询单列 | `userMapper.selectObjs(wrapper)` |

### Service 层方法（IService）

| 方法 | 说明 |
|------|------|
| `save` | 插入 |
| `saveBatch` | 批量插入 |
| `updateById` | 根据 ID 更新 |
| `update` | 条件更新 |
| `removeById` | 根据 ID 删除 |
| `remove` | 条件删除 |
| `getById` | 根据 ID 查询 |
| `list` | 条件查询列表 |
| `page` | 分页查询 |
| `count` | 统计数量 |

## 6. 数据更新（LambdaUpdateWrapper）

**项目规范：数据查询使用 `MPJLambdaWrapper`，数据更新使用 `LambdaUpdateWrapper`**

### 基本更新

```java
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;

// 单条更新 - 使用 LambdaUpdateWrapper
var wrapper = new LambdaUpdateWrapper<User>()
    .eq(User::getId, userId)
    .set(User::getName, "新名称")
    .set(User::getEmail, "new@example.com")
    .set(User::getUpdateTime, LocalDateTime.now());

userMapper.update(null, wrapper);

// 第一条参数传 null，第二条传 wrapper
```

### 动态条件更新

```java
// 根据条件动态设置字段
var wrapper = new LambdaUpdateWrapper<User>()
    .eq(User::getId, userId)
    .set(name != null, User::getName, name)
    .set(email != null, User::getEmail, email)
    .set(phone != null, User::getPhone, phone);

userMapper.update(null, wrapper);
```

### 批量更新

```java
// 批量更新状态
var wrapper = new LambdaUpdateWrapper<User>()
    .in(User::getId, ids)
    .set(User::getStatus, 0)
    .set(User::getUpdateTime, LocalDateTime.now());

userMapper.update(null, wrapper);
```

### 自增/自减更新

```java
// 方式1：先查询再更新（推荐，多数据库兼容）
var user = userMapper.selectById(userId);
if (user != null) {
    user.setLoginCount(user.getLoginCount() + 1);
    userMapper.updateById(user);
}

// 方式2：使用 setSql（不推荐，数据库绑定）
// var wrapper = new LambdaUpdateWrapper<User>()
//     .eq(User::getId, userId)
//     .setSql("login_count = login_count + 1");
// userMapper.update(null, wrapper);
```

### 软删除更新

```java
// 软删除单条记录
var wrapper = new LambdaUpdateWrapper<User>()
    .eq(User::getId, userId)
    .set(User::getDeleted, true)
    .set(User::getUpdateTime, LocalDateTime.now());

userMapper.update(null, wrapper);

// 软删除多条记录
var wrapper = new LambdaUpdateWrapper<User>()
    .in(User::getId, ids)
    .set(User::getDeleted, true);

userMapper.update(null, wrapper);
```

### Wrapper 使用场景区分

| 场景 | 使用 Wrapper | 说明 |
|------|-------------|------|
| 数据查询（单表/连表） | `MPJLambdaWrapper` | 支持 select、join、分页等查询操作 |
| 数据更新（UPDATE） | `LambdaUpdateWrapper` | 支持 set、eq、in 等更新操作 |
| 数据删除（DELETE） | `MPJLambdaWrapper` | 统一使用 `MPJLambdaWrapper`，保持代码风格一致 |

**注意事项**：
- 更新操作第一个参数传 `null`，第二个参数传 wrapper
- 优先使用 `updateById()` 进行单条更新，使用 `update(wrapper)` 进行条件更新
- **`MPJLambdaWrapper` 支持删除操作**：`delete(new MPJLambdaWrapper<Entity>().eq(Entity::getId, id))`

## 7. 实体类注解

```java
@Data
@TableName("sys_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    // 非数据库字段
    @TableField(exist = false)
    private String departmentName;

    // 逻辑删除字段
    @TableLogic
    private Integer deleted;

    // 填充字段
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
```

## 8. VO 类设计

```java
@Data
public class UserOrderVO {

    private Long userId;
    private String userName;
    private String orderNo;
    private BigDecimal totalAmount;
    
    // 非数据库字段需标注
    @TableField(exist = false)
    private List<OrderItem> items;
}
```

## 9. 一对多查询

```java
// 用户和订单（一对多）
@Data
@TableName("sys_user")
public class User {
    private Long id;
    private String username;
    
    // 非数据库字段，存储订单列表
    @TableField(exist = false)
    private List<Order> orders;
}

// 查询时使用子查询或分开查询
// 方式1：分开查询
var users = userMapper.selectList(wrapper);
for (var user : users) {
    var orders = orderMapper.selectList(
        new MPJLambdaWrapper<Order>().eq(Order::getUserId, user.getId())
    );
    user.setOrders(orders);
}

// 方式2：使用 mybatis-plus-join 的嵌套查询（有限支持）
```

## 10. 常见问题

### Q: 连表查询返回空？

检查：
1. VO 类字段是否用 `@TableField(exist = false)` 标注非数据库字段
2. 关联条件是否正确
3. 是否遗漏 `.eq(table::getDeleted, false)` 逻辑删除条件

### Q: 分页总数为 0？

确保分页插件已配置：

```java
@Configuration
public class MybatisPlusConfig {
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        var interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
```

### Q: 关联查询字段名冲突？

使用别名：

```java
.selectAs(DeptA::getName, UserVO::getDeptName)
.leftJoin(Dept.class, Dept::getId, User::getDeptId)
```

## 11. 项目实战示例

### 示例1：角色用户关联分页

```java
// RoleMemberMapper.java
default IPage<RoleMemberVO> selectUserPageByRoleCode(Page<RoleMemberVO> page, String roleCode, String keyword) {
    var wrapper = new MPJLambdaWrapper<RoleMember>()
        .selectAs(User::getId, RoleMemberVO::getUserId)
        .selectAs(User::getUsername, RoleMemberVO::getUsername)
        .selectAs(User::getNickname, RoleMemberVO::getNickname)
        .selectAs(Role::getName, RoleMemberVO::getRoleName)
        .leftJoin(User.class, User::getCode, RoleMember::getMemberCode)
        .leftJoin(Role.class, Role::getCode, RoleMember::getRoleCode)
        .eq(RoleMember::getRoleCode, roleCode)
        .like(keyword != null, User::getUsername, keyword)
        .eq(RoleMember::getDeleted, false);
    
    return selectJoinPage(page, RoleMemberVO.class, wrapper);
}
```

### 示例2：部门用户关联查询

```java
// 查询部门及其用户
var wrapper = new MPJLambdaWrapper<Department>();
wrapper.selectAs(Department::getId, DeptUserVO::getDeptId)
       .selectAs(Department::getDeptName, DeptUserVO::getDeptName)
       .selectAs(User::getId, DeptUserVO::getUserId)
       .selectAs(User::getUsername, DeptUserVO::getUsername)
       .leftJoin(User.class, User::getDepartmentId, Department::getId)
       .eq(Department::getDeleted, false)
       .eq(User::getDeleted, false);
```

## 12. SQL 打印配置（开发用）

```yaml
mybatis-plus:
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
```

或使用 p6spy 打印完整 SQL。