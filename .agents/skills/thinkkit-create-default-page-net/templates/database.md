# 数据库建表（EF Core EntityConfiguration + V* SQL 基线）模板

> **建表基线 = `dotnet-service/sql/V{version}__create_{module}_tables.sql`**，生成后**必须手工执行**。
> `EntityConfiguration` 只负责 EF Core 映射；表名、列名、类型必须与 SQL 脚本严格一致。
> EF Core `EnsureCreated` 仅用于本地空库快速起库，**不作为交付/验收依据**。

## 输出位置

```
dotnet-service/sql/V{version}__create_{module}_tables.sql                 # 建表基线（手工执行）
dotnet-service/src/Infrastructure/Persistence/EntityConfigurations/{Module}/{EntityName}Configuration.cs   # EF 映射
```

**约定**：
- 版本号 = `dotnet-service/sql/` 下现有 `V*` 最大值 +1（目录为空从 `V1` 开始；目录不存在则创建）
- 主表 + 子表放在同一模块的配置目录下，每个实体一个 `{EntityName}Configuration`
- SQL 脚本与 Configuration 同步生成，字段必须一一对应
- 脚本保持幂等：`CREATE TABLE IF NOT EXISTS` / `CREATE INDEX IF NOT EXISTS`

## 方言选择 ⭐

**方言跟随 `dotnet-service/src/Presentation/WebApi/appsettings.json` 的 `Database:Provider`**：

| Provider | 方言 |
|----------|------|
| `SQLite`（默认） | SQLite DDL |
| `Postgres` | PostgreSQL DDL |

## 标准字段（所有表必须包含，与 `BaseEntity` 一致）

> 这些列由 `AppDbContext.OnModelCreating` **统一映射**（连同 SCD2 的 `uid/valid_from/valid_to`），
> **各 `EntityConfiguration` 不要再重复写** `code/create_time/update_time/deleted/create_by_code/update_by_code/remark`。

| 字段 | SQLite | Postgres | 说明 |
|------|--------|----------|------|
| id | `INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT` | `BIGSERIAL PRIMARY KEY` | 主键 |
| code | `VARCHAR(50)` | `VARCHAR(50)` | 业务编码（详情/更新/删除均按 code） |
| uid | `TEXT` | `UUID` | SCD2 版本链标识（所有版本共用） |
| valid_from | `TEXT` | `TIMESTAMP` | 版本生效时间 |
| valid_to | `TEXT` | `TIMESTAMP` | 版本失效时间（NULL=当前版本） |
| create_time | `TEXT` | `TIMESTAMP` | 创建时间 |
| update_time | `TEXT` | `TIMESTAMP` | 更新时间 |
| deleted | `INTEGER NOT NULL DEFAULT 0` | `BOOLEAN NOT NULL DEFAULT FALSE` | 逻辑删除 |
| create_by_code | `VARCHAR(50)` | `VARCHAR(50)` | 创建人编码 |
| update_by_code | `VARCHAR(50)` | `VARCHAR(50)` | 更新人编码 |
| remark | `VARCHAR(500)` | `VARCHAR(500)` | 备注 |

## 业务字段类型映射

| 实体类型（MD 文档） | SQLite | Postgres |
|---------------------|--------|----------|
| 文本 | `VARCHAR(100)` | `VARCHAR(100)` |
| 长文本 | `TEXT` | `TEXT` |
| 整数 | `INTEGER` | `INTEGER` |
| 小数 | `NUMERIC(18,2)` | `NUMERIC(18,2)` |
| 布尔 | `INTEGER NOT NULL DEFAULT 0` | `BOOLEAN NOT NULL DEFAULT FALSE` |
| 日期 | `TEXT` | `DATE` |
| 日期时间 | `TEXT` | `TIMESTAMP` |
| 下拉 | `VARCHAR(20)` | `VARCHAR(20)` |
| 图片/附件 | `VARCHAR(500)` | `VARCHAR(500)` |
| 关联字段（外键编码） | `VARCHAR(64)` | `VARCHAR(64)` |

**规范要点**：
- ❌ 不生成 UNIQUE KEY 约束
- ❌ 不生成 FOREIGN KEY 约束
- ✅ 关联字段生成普通索引

## SQLite 完整 DDL 示例

```sql
-- ============================================================
-- 脚本模板：库存/客户表结构（生成到 sql/V{version}__create_*_tables.sql 并手工执行）
-- ============================================================

CREATE TABLE IF NOT EXISTS biz_customer (
  id          INTEGER      NOT NULL PRIMARY KEY AUTOINCREMENT,
  code        VARCHAR(50)  NOT NULL,
  name        VARCHAR(100) NOT NULL,
  sort        INTEGER      NOT NULL DEFAULT 0,
  status      VARCHAR(20)  NOT NULL DEFAULT 'ENABLED',
  dept_code   VARCHAR(64),
  remark      VARCHAR(500),
  create_time TEXT,
  update_time TEXT,
  deleted     INTEGER      NOT NULL DEFAULT 0,
  create_by_code VARCHAR(50),
  update_by_code VARCHAR(50),
  uid         TEXT,
  valid_from  TEXT,
  valid_to    TEXT
);

CREATE INDEX IF NOT EXISTS idx_biz_customer_code   ON biz_customer (code);
CREATE UNIQUE INDEX IF NOT EXISTS ux_biz_customer_uid_open ON biz_customer (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_biz_customer_uid ON biz_customer (uid);
CREATE INDEX IF NOT EXISTS idx_biz_customer_status ON biz_customer (status);
CREATE INDEX IF NOT EXISTS idx_biz_customer_dept   ON biz_customer (dept_code);

-- 子表：客户联系人
CREATE TABLE IF NOT EXISTS biz_customer_contact (
  id          INTEGER      NOT NULL PRIMARY KEY AUTOINCREMENT,
  code        VARCHAR(50)  NOT NULL,
  customer_code VARCHAR(50) NOT NULL,
  contact_name VARCHAR(100) NOT NULL,
  contact_phone VARCHAR(20),
  is_default  INTEGER      NOT NULL DEFAULT 0,
  remark      VARCHAR(500),
  create_time TEXT,
  update_time TEXT,
  deleted     INTEGER      NOT NULL DEFAULT 0,
  create_by_code VARCHAR(50),
  update_by_code VARCHAR(50),
  uid         TEXT,
  valid_from  TEXT,
  valid_to    TEXT
);

CREATE INDEX IF NOT EXISTS idx_biz_customer_contact_customer ON biz_customer_contact (customer_code);
CREATE UNIQUE INDEX IF NOT EXISTS ux_biz_customer_contact_uid_open ON biz_customer_contact (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_biz_customer_contact_uid ON biz_customer_contact (uid);
```

## Postgres 完整 DDL 示例

```sql
-- ============================================================
-- 脚本模板：PostgreSQL 方言（生成到 sql/V{version}__create_*_tables.sql 并手工执行）
-- 客户信息表结构参考
-- ============================================================

CREATE TABLE IF NOT EXISTS biz_customer (
  id          BIGSERIAL    PRIMARY KEY,
  code        VARCHAR(50)  NOT NULL,
  name        VARCHAR(100) NOT NULL,
  sort        INTEGER      NOT NULL DEFAULT 0,
  status      VARCHAR(20)  NOT NULL DEFAULT 'ENABLED',
  dept_code   VARCHAR(64),
  remark      VARCHAR(500),
  create_time TIMESTAMP,
  update_time TIMESTAMP,
  deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
  create_by_code VARCHAR(50),
  update_by_code VARCHAR(50),
  uid         UUID,
  valid_from  TIMESTAMP,
  valid_to    TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_biz_customer_code   ON biz_customer (code);
CREATE UNIQUE INDEX IF NOT EXISTS ux_biz_customer_uid_open ON biz_customer (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_biz_customer_uid ON biz_customer (uid);
CREATE INDEX IF NOT EXISTS idx_biz_customer_status ON biz_customer (status);
CREATE INDEX IF NOT EXISTS idx_biz_customer_dept   ON biz_customer (dept_code);

-- 子表：客户联系人
CREATE TABLE IF NOT EXISTS biz_customer_contact (
  id            BIGSERIAL    PRIMARY KEY,
  code          VARCHAR(50)  NOT NULL,
  customer_code VARCHAR(50) NOT NULL,
  contact_name  VARCHAR(100) NOT NULL,
  contact_phone VARCHAR(20),
  is_default    BOOLEAN      NOT NULL DEFAULT FALSE,
  remark        VARCHAR(500),
  create_time   TIMESTAMP,
  update_time   TIMESTAMP,
  deleted       BOOLEAN      NOT NULL DEFAULT FALSE,
  create_by_code VARCHAR(50),
  update_by_code VARCHAR(50),
  uid           UUID,
  valid_from    TIMESTAMP,
  valid_to      TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_biz_customer_contact_customer ON biz_customer_contact (customer_code);
CREATE UNIQUE INDEX IF NOT EXISTS ux_biz_customer_contact_uid_open ON biz_customer_contact (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_biz_customer_contact_uid ON biz_customer_contact (uid);
```

## 生成步骤

1. 读取 `dotnet-service/src/Presentation/WebApi/appsettings.json` 的 `Database:Provider` 确认实际库类型
2. 确定版本号：扫描 `dotnet-service/sql/V*`，取最大值 +1（目录为空用 `V1`；目录不存在则创建）
3. 生成 `dotnet-service/sql/V{version}__create_{module}_tables.sql`：主表 + 子表 + 索引（幂等，SQLite / Postgres 方言跟随 Provider）
4. 在 `EntityConfigurations/{Module}/` 下新增或修改 `{EntityName}Configuration`，表名/列名/类型与脚本严格一致
5. **提示用户手工执行（不自动运行）**：

   ```powershell
   # SQLite：<db> 为启动目录下的 app_data/WebApi.db
   db-sqlite.exe query <db> -f dotnet-service/sql/V{version}__create_{module}_tables.sql
   # 或
   sqlite3 <db> ".read dotnet-service/sql/V{version}__create_{module}_tables.sql"
   ```

   ```bash
   psql -h <host> -U <user> -d <db> -f dotnet-service/sql/V{version}__create_{module}_tables.sql
   ```

6. 执行后校验：`SELECT name FROM sqlite_master WHERE type='table' AND name='{table_name}';`（Postgres 用 `\dt`）

> ⚠️ **一致性要求**：SQL 脚本、`EntityConfiguration`、实体属性、前端契约四者的表名/列名/类型必须一致，否则 EF Core 查询或页面会报错。
> `EnsureCreated` 只在空库时按 Configuration 建表，不能替代本脚本，也不能保证已有库的结构变更。

### 单据表额外字段（需要审批的单据）

```csharp
// 实体：继承 BillEntity（BillStatus 属性由基类提供）
public partial class {EntityName} : BillEntity, ICopyable<{EntityName}> { ... }

// EntityConfiguration：**不要**写 bill_status，AppDbContext.OnModelCreating 已统一映射
//   Property(x => x.BillStatus).HasColumnName("bill_status").HasMaxLength(20).HasConversion<string>().IsRequired()
//   HasIndex(x => x.BillStatus).HasDatabaseName($"ix_{table}_bill_status")
```

> 规则见 `docs/单据审批规范.md`：有效性只认 `ARCHIVED`；关联引用只允许选 `ARCHIVED`；只有 `DRAFT` 可编辑。