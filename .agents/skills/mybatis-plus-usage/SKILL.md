---
name: mybatis-plus-usage
description: MyBatis-Plus 和 MyBatis-Plus-Join 常用功能及用法。包含单表 CRUD、分页查询、连表查询、多表关联分页等。当需要操作数据库、执行 SQL 查询、进行分页或连表查询时自动使用此技能。

> **注意**：本项目推荐使用 `var` 进行局部变量类型推断，示例代码均采用 `var` 写法。

# MyBatis-Plus & MyBatis-Plus-Join 用法指南

## 核心概念

项目已集成 `mybatis-plus-join-boot-starter`，所有 Mapper 继承 `MPJBaseMapper<T>`，支持连表查询。

## 1. 基础 CRUD（单表）

```java
// 查询
userMapper.selectById(id);
userMapper.selectList(new MPJLambdaWrapper<User>().eq(User::getStatus, 1));

// 插入
userMapper.insert(user);

// 更新
userMapper.updateById(user);
userMapper.update(null, new LambdaUpdateWrapper<User>().eq(User::getId, id).set(User::getName, "新名称"));

// 删除（软删除）
userMapper.update(null, new LambdaUpdateWrapper<User>().eq(User::getId, id).set(User::getDeleted, true));
userMapper.delete(new MPJLambdaWrapper<User>().eq(User::getStatus, 0));
```

## 2. 分页查询

```java
// 分页对象
var page = new Page<User>(pageNum, pageSize);

// 单表分页
var wrapper = new MPJLambdaWrapper<User>()
    .like(User::getUsername, keyword)
    .orderByDesc(User::getCreateTime);
    
var result = userMapper.selectPage(page, wrapper);
```

## 3. 连表查询（重要！）

```java
// 三表关联查询示例 - 推荐使用 var
var wrapper = new MPJLambdaWrapper<RoleMember>()
    .select(RoleMember::getId)                          // 选择主表字段
    .selectAs(User::getUsername, RoleMemberVO::getUsername)  // 别名映射到 VO
    .selectAs(Role::getName, RoleMemberVO::getRoleName)
    .leftJoin(Role.class, Role::getCode, RoleMember::getRoleCode)   // 左连接
    .leftJoin(User.class, User::getCode, RoleMember::getMemberCode)
    .eq(RoleMember::getRoleCode, roleCode)                 // 条件
    .eq(User::getDeleted, false)
    .orderByDesc(RoleMember::getCreateTime);

// 返回列表
var list = userMapper.selectJoinList(RoleMemberVO.class, wrapper);
```

## 4. 连表分页查询

```java
// 分页连表查询
var page = new Page<RoleMemberVO>(pageNum, pageSize);

var wrapper = new MPJLambdaWrapper<RoleMember>()
    .selectAs(User::getUsername, RoleMemberVO::getUsername)
    .selectAs(Role::getName, RoleMemberVO::getRoleName)
    .leftJoin(Role.class, Role::getCode, RoleMember::getRoleCode)
    .leftJoin(User.class, User::getCode, RoleMember::getMemberCode)
    .like(keyword != null, User::getUsername, keyword)
    .eq(RoleMember::getDeleted, false);

// 关键方法：selectJoinPage
var result = userMapper.selectJoinPage(page, RoleMemberVO.class, wrapper);
```

## 5. 常用方法对照表

| 场景 | 方法 |
|------|------|
| 单表列表 | `selectList(wrapper)` |
| 单表分页 | `selectPage(page, wrapper)` |
| 连表列表 | `selectJoinList(voClass, wrapper)` |
| 连表分页 | `selectJoinPage(page, voClass, wrapper)` |
| 单条记录 | `selectOne(wrapper)` |
| 统计数量 | `selectCount(wrapper)` |

## 6. 条件构造器

```java
// 条件链接
.eq(User::getStatus, 1)           // 等于
.ne(User::getStatus, 0)           // 不等于
.like(User::getName, "张")        // 模糊匹配
.in(User::getId, List.of(1,2,3))  // IN 查询
.isNull(User::getEmail)           // 为空
.isNotNull(User::getEmail)        // 不为空
.between(User::getAge, 18, 30)    // 范围
.gt(User::getAge, 18)             // 大于
.ge(User::getAge, 18)             // 大于等于
.lt(User::getAge, 30)             // 小于
.le(User::getAge, 30)             // 小于等于

// 逻辑运算
.and(w -> w.eq(...).like(...))   // AND 嵌套
.or(w -> w.eq(...).orEq(...))    // OR 嵌套

// 排序
.orderByAsc(User::getCreateTime)
.orderByDesc(User::getCreateTime)
```

## 7. 数据更新（重要！）

**项目规范：数据查询使用 `MPJLambdaWrapper`，数据更新使用 `LambdaUpdateWrapper`**

```java
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;

// 单字段更新
var updateWrapper = new LambdaUpdateWrapper<User>()
    .eq(User::getId, userId)
    .set(User::getName, "新名称")
    .set(User::getUpdateTime, LocalDateTime.now());

userMapper.update(null, updateWrapper);

// 多条件更新
var wrapper = new LambdaUpdateWrapper<User>()
    .eq(User::getStatus, 0)
    .set(User::getStatus, 1)
    .set(User::getUpdateTime, LocalDateTime.now());

userMapper.update(null, wrapper);

// 条件更新（动态条件）
var wrapper = new LambdaUpdateWrapper<User>()
    .eq(User::getId, userId)
    .set(name != null, User::getName, name)
    .set(email != null, User::getEmail, email);

userMapper.update(null, wrapper);

// 批量更新
var wrapper = new LambdaUpdateWrapper<User>()
    .in(User::getId, ids)
    .set(User::getStatus, 0);

userMapper.update(null, wrapper);

// 自增/自减更新
var obj = userMapper.selectById(id);
if (obj != null) {
    obj.setLoginCount(obj.getLoginCount() + 1);
    userMapper.updateById(obj);
}
```

**Wrapper 使用场景区分**：

| 场景 | 使用 Wrapper | 说明 |
|------|-------------|------|
| 数据查询（单表/连表） | `MPJLambdaWrapper` | 支持 select、join、分页等查询操作 |
| 数据更新（UPDATE） | `LambdaUpdateWrapper` | 支持 set、eq、in 等更新操作 |
| 数据删除（DELETE） | `MPJLambdaWrapper` | 统一使用 `MPJLambdaWrapper`，保持代码风格一致 |

**注意事项**：
- 更新操作第一个参数传 `null`，第二个参数传 wrapper
- `MPJLambdaWrapper` 支持删除操作：`delete(new MPJLambdaWrapper<Entity>().eq(Entity::getId, id))`

## 8. 项目中的实际用法

参考文件：`java-service/src/main/java/com/thinkkit/sysModule/sysRelation/infrastructure/mapper/RoleMemberMapper.java`

```java
// Mapper 接口继承 MPJBaseMapper
@Mapper
public interface RoleMemberMapper extends MPJBaseMapper<RoleMember> {
    
    // 默认方法实现连表查询
    default List<RoleMemberVO> selectUsersByRoleCode(String roleCode) {
        var wrapper = new MPJLambdaWrapper<>()
            .select(RoleMember::getId)
            .selectAs(User::getUsername, RoleMemberVO::getUsername)
            .leftJoin(Role.class, Role::getCode, RoleMember::getRoleCode)
            .leftJoin(User.class, User::getCode, RoleMember::getMemberCode)
            .eq(RoleMember::getRoleCode, roleCode)
            .eq(RoleMember::getDeleted, false);
        
        return selectJoinList(RoleMemberVO.class, wrapper);
    }
}
```

## 9. DISTINCT 自动处理

**重要特性**：当 `MPJLambdaWrapper.select()` 仅选择**单个字段**时，框架会自动添加 `DISTINCT`，无需手动调用。

```java
// 自动生成 SELECT DISTINCT role_code FROM ...
wrapper.select(RoleMember::getRoleCode);

// 如果需要多个字段去重，需在 Java 层面处理
return list.stream().distinct().collect(Collectors.toList());
```

## 10. selectAll 快速查询

**重要特性**：查询实体类的全部字段，使用 `selectAll(Entity.class)`，避免逐个字段 select。

```java
// 查询 Role 的所有字段
var wrapper = new MPJLambdaWrapper<Role>()
    .selectAll(Role.class)
    .leftJoin(RoleMember.class, RoleMember::getRoleCode, Role::getCode)
    .eq(RoleMember::getMemberCode, userCode);
```

## 11. 注意事项

- 连表查询需要 VO 类接收结果，使用 `@TableField(exist = false)` 标注非数据库字段
- 关联条件使用 Lambda 表达式，避免列名硬编码
- 分页查询需要确保 MyBatis-Plus 分页插件已配置
- `selectAll()` 一般仅调用一次，多次调用可能导致字段名重复
- **返回 VO 时统一使用 `selectAs()`**：所有字段都采用 `selectAs(Entity::getField, VO::getField)` 写法，确保代码风格统一、可维护性高

## 详细文档

- 更详细的用法示例见 [examples/reference.md](examples/reference.md)