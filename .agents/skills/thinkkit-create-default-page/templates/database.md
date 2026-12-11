# 数据库模板（SQLite / V* 建表基线）

> **新业务模块的建表基线 = `java-service/sql/V{version}__create_{module}_tables.sql`**，生成后**必须手工执行**。
> `db/init.sql` 冻结为系统表 + 种子基线，**不再追加业务表 DDL**。
> DDL 必须与实体 `@TableField` 严格一致。

## DDL 规范

### 标准字段（所有表必须包含）

```sql
id             INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
code           TEXT DEFAULT NULL,      -- 业务主键（详情/更新/删除均按 code）

-- SCD2 拉链版本字段（全表统一，缺一不可）
uid            TEXT DEFAULT NULL,      -- 版本链标识（同一实体所有版本共用）
valid_from     TEXT DEFAULT NULL,      -- 版本生效时间
valid_to       TEXT DEFAULT NULL,      -- 版本失效时间（NULL = 当前版本）

deleted        INTEGER NOT NULL DEFAULT 0,
create_time    TEXT DEFAULT NULL,
update_time    TEXT DEFAULT NULL,
create_by_code TEXT DEFAULT NULL,      -- 创建人编码
update_by_code TEXT DEFAULT NULL,      -- 更新人编码
remark         TEXT DEFAULT NULL
```

**要点**

- SQLite 不支持 `COMMENT`：字段含义写在 V* 脚本的行内 `--` 注释里
- 时间统一 `TEXT`（ISO8601 字符串），由 MyBatis-Plus 自动填充
- **不建 `uid_open` 列**（SQLite 生成列语法与旧脚本不兼容），改用部分唯一索引：

```sql
CREATE UNIQUE INDEX IF NOT EXISTS ux_{table}_uid_open ON {table} (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_{table}_uid ON {table} (uid);
```

> 查询默认只返回当前版本（`Scd2CurrentVersionInterceptor` 自动追加 `valid_to IS NULL`）；
> 更新走「关旧开新」；删除仅 `deleted = 1`，不新增版本行。

### 完整 DDL 示例

```sql
-- ---------------------------- biz_customer ----------------------------
CREATE TABLE IF NOT EXISTS biz_customer (
    id             INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    name           TEXT NOT NULL,
    customer_type  TEXT DEFAULT NULL,        -- 枚举名称：ENTERPRISE/PERSONAL
    customer_level TEXT DEFAULT NULL,
    contact_person TEXT DEFAULT NULL,
    contact_phone  TEXT DEFAULT NULL,
    address        TEXT DEFAULT NULL,
    dept_code      TEXT DEFAULT NULL,        -- 关联部门编码
    status         TEXT DEFAULT 'ENABLED',
    sort           INTEGER DEFAULT 0,
    code           TEXT DEFAULT NULL,
    create_time    TEXT DEFAULT NULL,
    update_time    TEXT DEFAULT NULL,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    deleted        INTEGER NOT NULL DEFAULT 0,
    uid            TEXT DEFAULT NULL,
    valid_from     TEXT DEFAULT NULL,
    valid_to       TEXT DEFAULT NULL,
    remark         TEXT DEFAULT NULL
);

CREATE INDEX IF NOT EXISTS ix_biz_customer_code ON biz_customer (code);
CREATE INDEX IF NOT EXISTS ix_biz_customer_status ON biz_customer (status);
CREATE INDEX IF NOT EXISTS ix_biz_customer_dept ON biz_customer (dept_code);
CREATE UNIQUE INDEX IF NOT EXISTS ux_biz_customer_uid_open ON biz_customer (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_biz_customer_uid ON biz_customer (uid);

-- ---------------------------- biz_customer_contact（子表） ----------------------------
CREATE TABLE IF NOT EXISTS biz_customer_contact (
    id             INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    customer_code  TEXT NOT NULL,            -- 关联主表 code
    contact_name   TEXT NOT NULL,
    contact_phone  TEXT DEFAULT NULL,
    is_default     INTEGER NOT NULL DEFAULT 0,
    code           TEXT DEFAULT NULL,
    create_time    TEXT DEFAULT NULL,
    update_time    TEXT DEFAULT NULL,
    create_by_code TEXT DEFAULT NULL,
    update_by_code TEXT DEFAULT NULL,
    deleted        INTEGER NOT NULL DEFAULT 0,
    uid            TEXT DEFAULT NULL,
    valid_from     TEXT DEFAULT NULL,
    valid_to       TEXT DEFAULT NULL,
    remark         TEXT DEFAULT NULL
);

CREATE INDEX IF NOT EXISTS ix_biz_customer_contact_customer ON biz_customer_contact (customer_code);
CREATE UNIQUE INDEX IF NOT EXISTS ux_biz_customer_contact_uid_open ON biz_customer_contact (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_biz_customer_contact_uid ON biz_customer_contact (uid);
```

**DDL 规范要点**

- ❌ 不生成 FOREIGN KEY 约束；关联列统一 `{ref_entity}_code TEXT` + 普通索引
- ❌ 不写 `COMMENT` / `ENGINE=` / `CHARSET` / `AUTO_INCREMENT=`（SQLite 不支持）
- ❌ 不用 `{parent}_id` / `BIGINT` 做关联（全库 code 化）
- ✅ 幂等：`CREATE TABLE IF NOT EXISTS` / `CREATE INDEX IF NOT EXISTS`
- ✅ 唯一约束只允许 SCD2 的 `ux_{table}_uid_open`（部分索引）

### 字段类型映射（业务类型 → SQLite）

| 业务类型 | SQLite 类型 | 备注 |
|----------|-------------|------|
| 名称/标题 | `TEXT` | `NOT NULL` |
| 编码 | `TEXT` | |
| 描述/备注 | `TEXT` | |
| 长文本 | `TEXT` | |
| 价格/金额 | `NUMERIC(18,2)` | `DEFAULT 0` |
| 数量/库存 | `INTEGER` | `DEFAULT 0` |
| 排序 | `INTEGER` | `DEFAULT 0` |
| 布尔 | `INTEGER` | 0/1；实体侧 `Boolean` |
| 状态（枚举 `IEnum<String>`） | `TEXT` | 存枚举名称，如 `ENABLED` |
| 外键（关联编码） | `TEXT` | 列名 `{ref_entity}_code` |
| 时间 | `TEXT` | ISO8601 字符串 |
| 日期 | `TEXT` | `yyyy-MM-dd` |

---

## SQL 脚本落地（Java 工程无 Flyway）

| 场景 | 路径 | 说明 |
|------|------|------|
| 建表（新业务模块） | `java-service/sql/V{version}__create_{module}_tables.sql` | 主表 + 子表 + 索引（SQLite 方言），**手工执行** |
| 系统表基线 | `java-service/src/main/resources/db/init.sql` | 启动时自动执行，只含系统表 + 种子，不再追加业务表 |
| 开发库重置 | 删除 `java-service/data/thinkkit.db*` 后重启 | 先重建系统表，再按顺序手工执行 `java-service/sql/V*.sql` |

**命名规则**

- 新业务模块按版本拆文件：`V{version}__create_{module}_tables.sql`；版本号取现有 `V*` 最大值 +1（空目录从 `V1` 开始）
- 一个模块一个文件，包含该模块主表与全部子表
- 表名/列名与实体 `@TableField` 严格一致
- 不使用 Flyway；脚本随代码提交，由人工执行

**手工执行**

```powershell
# 本地库
db-sqlite.exe query java-service/data/thinkkit.db -f java-service/sql/V{version}__create_{module}_tables.sql
# 或
sqlite3 java-service/data/thinkkit.db ".read java-service/sql/V{version}__create_{module}_tables.sql"
```

执行后校验：`SELECT name FROM sqlite_master WHERE type='table' AND name='{table_name}';`

### 单据表额外字段（需要审批的单据）

```sql
bill_status TEXT NOT NULL DEFAULT 'DRAFT',   -- DRAFT/IN_APPROVAL/ARCHIVED/CLOSED

CREATE INDEX IF NOT EXISTS ix_{table}_bill_status ON {table} (bill_status);
```

> 实体**继承 `BillEntity`**，不要重复声明 `billStatus` 字段（基类已带 `@TableField("bill_status")`）。
> 规则见 `docs/单据审批规范.md`：有效性只认 `ARCHIVED`；关联引用只允许选 `ARCHIVED`；只有 `DRAFT` 可编辑。

### 存量库升级（SQLite）

SQLite 的 `ALTER TABLE` 能力有限（不能改列类型、不能加约束），按场景选择：

| 场景 | 做法 |
|---|---|
| 开发期 | 删除 `data/thinkkit.db*` 后重启（重建系统表），再手工执行 `java-service/sql/V*.sql` |
| 生产补列 | 新增一个 V* 脚本，内容为 `ALTER TABLE ... ADD COLUMN`（仅能加列），手工执行 |
| 生产改结构 | 新增 V* 脚本：新建 `{table}_new` → 拷数据 → 改索引/改名（12-step），手工执行 |

> 生产/测试的结构变更同样以**新的 V* 脚本**为准，不允许在库上临时手改而不留脚本。

补齐 SCD2 列与索引（仅适用于"加列"场景）：

```sql
ALTER TABLE {table} ADD COLUMN uid TEXT DEFAULT NULL;
ALTER TABLE {table} ADD COLUMN valid_from TEXT DEFAULT NULL;
ALTER TABLE {table} ADD COLUMN valid_to TEXT DEFAULT NULL;

UPDATE {table} SET uid = lower(hex(randomblob(16))) WHERE uid IS NULL;
UPDATE {table} SET valid_from = COALESCE(create_time, datetime('now','localtime')) WHERE valid_from IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_{table}_uid_open ON {table} (uid) WHERE valid_to IS NULL;
CREATE INDEX IF NOT EXISTS ix_{table}_uid ON {table} (uid);
```
