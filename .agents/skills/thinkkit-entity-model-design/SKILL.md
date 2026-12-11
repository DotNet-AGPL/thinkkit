---
name: thinkkit-entity-model-design
description: 基于实体模型设计文档，快速生成多实体 MD 文档。用于新建业务模块、创建管理页前的数据模型设计。
---

# 实体模型设计

根据用户提供的实体需求，生成可修改的实体模型 MD 文档。

## 输出文件

在 `./docs/entity-model/{模块名}/` 目录下创建 `{实体名}.md`，模板如下：

```markdown
# {模块名} 实体模型设计

> 业务模块的实体模型设计，用于后续生成管理页面和数据库表。

## 业务实体

### {实体名}

**表名：{表名}**

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|--------|----------|----------|----------|------------|------------|
| {字段1} | {类型} | {备注} | {字段名} | {类型} | {备注} |
| {字段2} | {类型} | {备注} | {字段名} | {类型} | {备注} |
| ... | | | | | |

### {字段名} 字段说明（{字段中文名}）

**枚举类型：String**

| 值 | 文本 | 编码 |
|----|------|------|
| ACTIVE | {选项1文本} | 激活状态 |
| INACTIVE | {选项2文本} | 未激活状态 |
| ... | ... | ... |

> **枚举规范**：
> - 使用 String 类型枚举，如 `ACTIVE`, `INACTIVE`, `PENDING`
> - 编码采用大写英文，下划线分隔
> - 数据库字段类型为 TEXT（存枚举名称）
> - 后端使用 IEnum<String> 接口实现

### 子实体：{子实体名}

**表名：{子表名}**
**关联关系**：{主实体名} (一) ←→ {子实体名} (多)

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|--------|----------|----------|----------|------------|------------|
| {主表}编码 | 文本 | 关联主表 | {parent}_code | TEXT | 必填，索引 |
| {字段1} | {类型} | {备注} | {字段名} | {类型} | {备注} |
| {字段2} | {类型} | {备注} | {字段名} | {类型} | {备注} |
| ... | | | | | |

### {字段名} 字段说明（{字段中文名}）

**枚举类型：String**

| 值 | 文本 |
|----|------|
| ACTIVE | {选项1文本} |
| INACTIVE | {选项2文本} |

---

### 多子实体支持

当业务需要多个子实体时，可添加多个 `### 子实体：` 章节，每个章节生成一个独立的子表：

```markdown
### 子实体：货源渠道

**表名：biz_goods_channel**
**关联关系**：商品 (一) ←→ 货源渠道 (多)

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|--------|----------|----------|----------|------------|------------|
| 商品编码 | 文本 | 关联商品 | goods_code | TEXT | 必填，索引 |
| 渠道名称 | 文本 | | channel_name | TEXT | 必填 |

### 子实体：商品标签

**表名：biz_goods_tag**
**关联关系**：商品 (一) ←→ 商品标签 (多)

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|--------|----------|----------|----------|------------|------------|
| 商品编码 | 文本 | 关联商品 | goods_code | TEXT | 必填，索引 |
| 标签名称 | 文本 | | tag_name | TEXT | 必填 |
```

**识别规则**：
- 遍历所有以 `### 子实体：` 开头的章节
- 每个章节独立生成一个子表
- 建表 SQL 按顺序生成所有子表

**场景覆盖**：
| 场景 | 子实体章节数 | 生成的表 |
|------|--------------|----------|
| 无子实体 | 0 | 仅主表 |
| 单子实体 | 1 | 主表 + 1 个子表 |
| 多子实体 | N | 主表 + N 个子表 |

---

## BaseEntity（所有实体继承）

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|--------|----------|----------|----------|------------|------------|
| 业务编码 | 文本 | 业务主键 | code | TEXT | 详情/更新/删除均按 code |
| 主键ID | 整数 | 自增主键 | id | INTEGER | 主键ID，自增 |
| 创建时间 | 日期时间 | | create_time | TEXT | 创建时间 |
| 创建人 | 文本 | 用户编码 | create_by_code | TEXT | 创建人编码 |
| 更新时间 | 日期时间 | | update_time | TEXT | 更新时间 |
| 更新人 | 文本 | 用户编码 | update_by_code | TEXT | 更新人编码 |
| 删除标记 | 布尔 | 0正常,1删除 | deleted | INTEGER | 删除标记(0正常,1删除) |
| 备注 | 长文本 | | remark | TEXT | 备注 |
| 版本链 | 文本 | SCD2 | uid | TEXT | 同一实体所有版本共用 |
| 生效时间 | 日期时间 | SCD2 | valid_from | TEXT | 版本生效时间 |
| 失效时间 | 日期时间 | SCD2 | valid_to | TEXT | NULL=当前版本 |

---

## 建表SQL

根据字段定义自动生成建表 SQL，包含：
- 业务字段
- BaseEntity 继承字段（code, create_time, create_by_code, update_time, update_by_code, deleted, remark, uid, valid_from, valid_to）
- 索引（根据表字段备注中的"索引"自动生成）
- 子表自动生成外键索引

```sql
-- ===============================================
-- {实体名}表 ({表名})
-- ===============================================
-- 业务模块：{模块名}
-- 创建时间：{创建日期}
-- 数据库：SQLite（方言与 java-service/sql/V* 一致，幂等）

CREATE TABLE IF NOT EXISTS `{表名}` (
    -- 主键
    `id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,

    -- 业务字段
    `{文本字段}` TEXT,
    `{枚举字段}` TEXT DEFAULT 'ACTIVE',   -- ACTIVE-{文本1}, INACTIVE-{文本2}
    `{数字字段}` INTEGER,

    -- BaseEntity 字段
    `code` TEXT,                          -- 业务主键
    `create_time` TEXT,
    `create_by_code` TEXT,                -- 创建人编码
    `update_time` TEXT,
    `update_by_code` TEXT,                -- 更新人编码
    `deleted` INTEGER NOT NULL DEFAULT 0, -- 0-正常，1-删除
    `remark` TEXT,
    `uid` TEXT,                           -- SCD2 版本链
    `valid_from` TEXT,
    `valid_to` TEXT                       -- NULL = 当前版本
);

-- 索引
CREATE INDEX IF NOT EXISTS idx_{表名}_{字段名} ON `{表名}` (`{字段名}`);
CREATE INDEX IF NOT EXISTS idx_{表名}_create_time ON `{表名}` (`create_time`);
CREATE INDEX IF NOT EXISTS idx_{表名}_code ON `{表名}` (`code`);
CREATE UNIQUE INDEX IF NOT EXISTS ux_{表名}_uid_open ON `{表名}` (`uid`) WHERE `valid_to` IS NULL;
CREATE INDEX IF NOT EXISTS ix_{表名}_uid ON `{表名}` (`uid`);

-- ===============================================
-- {子实体名}表 ({子表名})
-- ===============================================
-- 业务模块：{模块名}
-- 关联主表：{表名}
-- 创建时间：{创建日期}

CREATE TABLE IF NOT EXISTS `{子表名}` (
    -- 主键
    `id` INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,

    -- 外键字段（关联主表 code）
    `{parent}_code` TEXT NOT NULL,

    -- 业务字段
    `{文本字段}` TEXT,
    `{枚举字段}` TEXT DEFAULT 'ACTIVE',
    `{数字字段}` INTEGER,

    -- BaseEntity 字段
    `code` TEXT,
    `create_time` TEXT,
    `create_by_code` TEXT,
    `update_time` TEXT,
    `update_by_code` TEXT,
    `deleted` INTEGER NOT NULL DEFAULT 0,
    `remark` TEXT,
    `uid` TEXT,
    `valid_from` TEXT,
    `valid_to` TEXT
);

-- 索引
CREATE INDEX IF NOT EXISTS idx_{子表名}_{parent}_code ON `{子表名}` (`{parent}_code`);
CREATE UNIQUE INDEX IF NOT EXISTS ux_{子表名}_uid_open ON `{子表名}` (`uid`) WHERE `valid_to` IS NULL;
CREATE INDEX IF NOT EXISTS ix_{子表名}_uid ON `{子表名}` (`uid`);
```

---

## 实体类型 → 前端组件 映射表

### 字段类型 (FieldType) 定义

| 字段类型 | 前端组件 | 说明 |
|----------|----------|------|
| text | el-input | 文本输入 |
| textarea | el-input (textarea) | 长文本 |
| number | el-input-number | 数字 |
| switch | el-switch | 开关 |
| radio | el-radio-group | 单选组 |
| date | el-date-picker | 日期 |
| datetime | el-date-picker (datetime) | 日期时间 |
| time | el-time-picker | 时间 |
| select | el-select | 下拉单选/多选 |
| cascader | el-cascader | 级联选择 |
| image | 上传组件 | 单图 |
| images | 上传组件 | 多图 |
| file | 上传组件 | 单文件 |
| files | 上传组件 | 多文件 |
| custom | 自定义组件 | 部门/用户选择器等 |

### 实体类型 → 字段类型 映射

| 实体类型 | 子类型 | 字段类型 | 前端组件 |
|----------|--------|----------|----------|
| 文本 | 普通 | text | el-input |
| 文本 | 手机号 | text | el-input + 手机号正则 |
| 文本 | 邮箱 | text | el-input + 邮箱正则 |
| 文本 | 身份证 | text | el-input + 身份证正则 |
| 长文本 | 普通 | textarea | el-input (textarea) |
| 整数 | 普通 | number | el-input-number |
| 小数 | 普通 | number | el-input-number + precision |
| 布尔 | 开关 | switch | el-switch |
| 布尔 | 单选 | radio | el-radio-group |
| 日期 | 日期 | date | el-date-picker |
| 日期时间 | 日期 | date | el-date-picker |
| 日期时间 | 日期时间 | datetime | el-date-picker |
| 日期时间 | 时间 | time | el-time-picker |
| 下拉 | 单选 | select | el-select |
| 下拉 | 多选 | select | el-select (multiple) |
| 下拉 | 省市区 | cascader | el-cascader |
| 下拉 | 部门 | custom | 自定义部门选择器 |
| 下拉 | 用户 | custom | 自定义用户选择器 |
| 图片 | 单图 | image | 上传组件 |
| 图片 | 多图 | images | 上传组件 |
| 附件 | 单文件 | file | 上传组件 |
| 附件 | 多文件 | files | 上传组件 |

---

## 字段类型说明

### 实体类型

| 类型 | 说明 | 适用场景 |
|------|------|----------|
| 文本 | TEXT | 短文本，如姓名、标题 |
| 长文本 | TEXT | 长文本，如描述、备注 |
| 整数 | INTEGER | 数量、计数 |
| 小数 | NUMERIC(18,2) | 精确金额、百分比 |
| 下拉 | TEXT | 单选/多选枚举，使用String类型 |
| 布尔 | INTEGER | 开关状态(0/1) |
| 日期 | TEXT | 仅日期，如生产日期、订单日期、生日 |
| 日期时间 | TEXT | 日期+时间，如创建时间、更新时间、下单时间 |
| 图片 | TEXT | 图片URL地址 |
| 附件 | TEXT | 附件URL/路径 |

### 下拉组件子类型

- 单选：下拉选择单个值
- 多选：下拉选择多个值
- 省市区：三级级联选择
- 部门：组织架构选择
- 用户：用户选择

### 表字段备注说明

- 索引：需要创建索引的字段
- 必填：非空约束
- 默认：默认值说明

---

> 设计说明：
> - 所有实体自动继承BaseEntity的标准字段，无需重复展示
> - 表名默认由AI根据实体名翻译为英文（使用下划线命名）
> - 表字段名默认由AI根据实体名翻译为英文（使用下划线命名）
> - 表字段类型由AI根据实体类型和实际业务场景给出最佳选择
> - 表字段备注用于标注特殊要求，如索引、必填等
```

## 工作流程

1. **询问用户需求**：了解要设计的业务模块和实体
2. **生成实体模型**：根据用户描述生成完整的实体模型 MD 文档
3. **生成建表SQL**：根据字段定义自动生成建表 SQL（包含索引、BaseEntity 字段）
4. **提供预览**：展示生成的文档内容供用户确认
5. **用户修改**：根据用户反馈调整实体字段
6. **确认完成**：用户确认后，每个实体保存为 `./docs/entity-model/{模块名}/{实体名}.md`

## 命名规范

- 表名：使用下划线命名，全小写，业务表前缀 `biz_`（系统/个人域用 `sys_` / `personal_`），如 `biz_customer`, `biz_order_detail`
- 表字段名：使用下划线命名，全小写，如 `customer_name`, `order_amount`
- 表字段类型：根据实际数据选择最佳类型

## 单据实体（需要审批）

需要审批的单据（报销 / 合同 / 采购 / 变更单…）除业务字段外，**必须**额外声明单据状态字段：

| 字段名 | 实体类型 | 实体备注 | 表字段名 | 表字段类型 | 表字段备注 |
|--------|----------|----------|----------|------------|------------|
| 单据状态 | 下拉 | 待提交/审批中/已归档/已关闭 | bill_status | TEXT | 必填，默认 DRAFT，索引 |

- 枚举固定为 `DRAFT / IN_APPROVAL / ARCHIVED / CLOSED`，**不要**与业务 `status` 混用
- 实体**继承 `BillEntity`**（Java: `com.thinkkit.common.BillEntity` / .NET: `Domain.Common.BillEntity`），**不要**重复声明单据状态字段
- 建表 SQL 追加 `CREATE INDEX IF NOT EXISTS ix_{table}_bill_status ON {table} (bill_status);`
- 完整规则见 `docs/单据审批规范.md`（有效性只认 ARCHIVED、关联只引用 ARCHIVED、仅 DRAFT 可编辑）

## 注意事项

- 每个实体只需列出业务字段，BaseEntity 字段自动继承
- 下拉类型需要明确子类型（单选/多选/省市区/部门/用户）
- 需要索引/必填的字段在表字段备注中说明
- 建表SQL中索引生成规则：
  - "索引"关键字：生成 INDEX
  - 主键字段自动生成 PRIMARY KEY
  - create_time 字段自动生成索引（便于分页排序）
- 下拉字段需在"{字段名} 字段说明"章节中列出所有枚举值和文本（使用String枚举如ACTIVE/INACTIVE）
- **枚举字段规范**：
  - 数据库使用 TEXT 存储枚举名称
  - 枚举值使用大写英文，下划线分隔（如 ORDER_STATUS, PAYMENT_TYPE）
  - 后端使用 IEnum<String> 接口，@JsonValue 注解在 getValue() 方法
  - 前端 TypeScript 使用 string 类型定义枚举
- **子实体识别规则**：
  - 章节标题以"### 子实体："开头的识别为子实体
  - 子表必须包含外键字段 `{parent}_code`（关联主表 `code`，**不用 `{parent}_id` 数字关联**）
  - 外键字段自动生成索引 `CREATE INDEX idx_{子表名}_{parent}_code ON {子表名} ({parent}_code)`
  - 不生成 FOREIGN KEY 约束，保持灵活性
- 不生成 UNIQUE KEY 约束
- 该技能仅用于生成实体模型文档，不执行代码生成