# 示例输入

## MD 文档格式示例

### 输入格式

用户提供以下信息：
  md文档完整路径（必填）
  实体名称（必填），如"客户信息"
  表名前缀（可选，默认 biz_）
  所属模块（必填，若 md 文档中缺失则需用户提供）

### MD 文档示例：客户信息

```markdown
# 客户管理 实体模型设计

## 业务实体

### 客户信息

**实体名：Customer**

**表名：biz_customer**

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|        |          |          |          |            |            |
| 客户名称 | 文本 | | name | TEXT | 必填 |
| 客户编码 | 文本 | | code | TEXT | 必填，索引 |
| 客户类型 | 下拉 | 单选：企业/个人 | customer_type | TEXT | 必填，索引 |
| 联系人 | 文本 | | contact_person | TEXT | |
| 联系电话 | 文本 | 手机号 | contact_phone | TEXT | 索引 |
| 联系地址 | 长文本 | | address | TEXT | |
| 客户等级 | 下拉 | 单选：VIP/普通/潜在 | customer_level | TEXT | |
| 所属部门 | 文本 | 关联部门的名称字段 | dept_code | TEXT | 关联部门，索引 |
| 启用状态 | 布尔 | | status | INTEGER | 默认1启用 |
| 备注 | 长文本 | | remark | TEXT | |
```

### 解析结果

  实体中文名：客户信息
  实体名（PascalCase）：Customer
  实体名（camelCase）：customer
  所属模块（包名）：`sysCustomer`
  路由聚合（{aggregate}）：`customer`
  页面子路由（{page}）：`manage`
  页面名（{PageName}）：`CustomerManage`
  表名：`biz_customer`

生成文件（示例）：
  SQL 脚本：`java-service/src/main/resources/db/init.sql`（唯一入口，追加 SQLite 建表 DDL）
  Entity：`com.thinkkit.sysModule.sysCustomer.domain.Customer`
  查询条件：`com.thinkkit.sysModule.sysCustomer.domain.CustomerManageQuery`（record）
  仓储接口：`com.thinkkit.sysModule.sysCustomer.domain.CustomerRepository`
  Mapper：`com.thinkkit.sysModule.sysCustomer.infrastructure.mapper.CustomerMapper`
  仓储实现：`com.thinkkit.sysModule.sysCustomer.infrastructure.persistence.CustomerRepositoryImpl`
  AppService：`com.thinkkit.sysModule.sysCustomer.application.CustomerManageAppService`
  DTO：`com.thinkkit.sysModule.sysCustomer.dto.CustomerManageDTO`
  VO：`com.thinkkit.sysModule.sysCustomer.vo.CustomerManageVO`
  Controller：`com.thinkkit.sysModule.sysCustomer.controller.CustomerManageController`（路由 `/customer/manage`）
  前端页面：`vue-app/src/views/customer/CustomerManage.vue`
  前端 API：`vue-app/src/api/customer/customerManage.ts`
  前端类型：`vue-app/src/types/customer/customerManage.ts`
  前端路由：`vue-app/src/router/modules/customer.ts`（注册到 `vue-app/src/router/index.ts`）

### 关联字段解析

  字段：所属部门
  备注：关联部门的名称字段
  解析为：
    Java 字段：`deptCode`（String）
    关联实体：`Department`
    显示字段：`deptName`（String）
    Mapper 连表查询生成 `leftJoin(Department.class, Department::getCode, Customer::getDeptCode)` + `selectAs(Department::getName, CustomerManageVO.PageVO::getDeptName)`
    前端生成下拉选择器，通过自身 Controller 的 `/customer/manage/dept options` 端点获取选项（接口聚合原则）

### 子实体示例（可选）

```markdown
### 子实体：客户联系人

**表名：biz_customer_contact**
**关联关系**：客户 (一) ←→ 客户联系人 (多)

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|        |          |          |          |            |            |
| 客户编码 | 文本 | 关联客户 | customer_code | TEXT | 必填，索引 |
| 联系人姓名 | 文本 | | contact_name | TEXT | 必填 |
| 联系电话 | 文本 | | contact_phone | TEXT | |
```

解析：子实体 `CustomerContact` → 内嵌 `CustomerManageVO.CustomerContactVO` / `CustomerManageDTO.CustomerContactDTO`；
保存字段 `customerContacts`；Service 生成 `saveCustomerContacts/loadCustomerContacts/deleteCustomerContacts`，随主表级联保存/软删除。

   

## 字段类型 → 前端组件映射

| 实体类型 | 前端组件 |
|          |          |
| 文本 | el input |
| 长文本 | el input (textarea) |
| 整数 | el input number |
| 小数 | el input number |
| 布尔 | el switch |
| 日期 | el date picker |
| 日期时间 | el date picker |
| 下拉 | el select |
| 图片 | ImageUpload |
| 附件 | GeneralFileUpload |

   

## 字段类型 → Java 类型映射（与后端实体对齐）

| 实体类型 | Java 类型 | 说明 |
|          |           |      |
| 文本 | String | |
| 长文本 | String | |
| 整数 | Integer | |
| 小数 | BigDecimal | |
| 布尔 | **Boolean** | 数据库 `INTEGER`（0/1），JSON 序列化为 `true/false` |
| 日期 | LocalDate | 数据库 `TEXT` |
| 日期时间 | LocalDateTime | 数据库 `TEXT`，JSON 格式 `yyyy-MM-dd HH:mm:ss` |
| 下拉 | **String**（枚举名称） | 后端内嵌枚举 `IEnum<String>` + `@JsonValue`，如 `ENABLED`/`DISABLED` |
| 图片 | String | 存 URL/路径 |
| 附件 | String | 存 `GeneralFileUpload` 的 JSON |

> ⚠️ 布尔字段前端类型为 `boolean`（`true/false`）；下拉/状态字段前端类型为字符串枚举名称。
