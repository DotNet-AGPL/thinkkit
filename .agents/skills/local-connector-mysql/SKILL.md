---
name: local-connector-mysql
description: 连接 MySQL 数据库，执行查询、数据操作和数据库管理
---

## 前置依赖

- Node.js
- 本地 npm 依赖: `mysql2`

检查依赖是否已安装：
```bash
ls .opencode/skills/local-connector-mysql/node_modules
```

如果未安装，AI 将自动运行：
```bash
cd .opencode/skills/local-connector-mysql && npm install
```

## 触发条件

当用户提出以下需求时触发此 skill：
- "连接 MySQL 数据库"
- "查询数据库"
- "执行 SQL 语句"
- "管理 MySQL 数据"

## 使用流程

1. **确认连接信息**：获取 MySQL 连接参数（host、port、user、password、database）
2. **检查依赖**：确认 `node_modules` 已安装，如未安装则自动运行 `npm install`
3. **执行操作**：运行连接脚本或查询脚本
4. **验证结果**：确认操作成功并返回结果

## 连接 MySQL

```bash
node .opencode/skills/local-connector-mysql/scripts/connect.js <host> <user> <password> <database> [-p port]
```

## 执行 SQL 查询

```bash
node .opencode/skills/local-connector-mysql/scripts/query.js <host> <user> <password> <database> -q "SELECT * FROM table" [-p port]
```

## 脚本参数

### connect.js

| 参数 | 说明 | 示例 |
|------|------|------|
| `host` | MySQL 服务器地址（必填） | `localhost` |
| `user` | 用户名（必填） | `root` |
| `password` | 密码（必填） | `password123` |
| `database` | 数据库名（必填） | `mydb` |
| `-p, --port` | 端口号（可选，默认 3306） | `-p 3306` |

### query.js

| 参数 | 说明 | 示例 |
|------|------|------|
| `host` | MySQL 服务器地址（必填） | `localhost` |
| `user` | 用户名（必填） | `root` |
| `password` | 密码（必填） | `password123` |
| `database` | 数据库名（必填） | `mydb` |
| `-q, --query` | SQL 查询语句（必填） | `-q "SELECT * FROM users"` |
| `-p, --port` | 端口号（可选，默认 3306） | `-p 3306` |
| `-f, --file` | 从文件读取 SQL（可选） | `-f script.sql` |
| `-o, --output` | 输出文件格式（可选，默认 json） | `-o csv` |

## 支持的操作

| 操作类型 | 说明 |
|----------|------|
| SELECT | 查询数据，返回 JSON 或 CSV 格式 |
| INSERT | 插入数据，返回影响的行数和新插入的 ID |
| UPDATE | 更新数据，返回影响的行数 |
| DELETE | 删除数据，返回影响的行数 |
| CREATE/DROP/ALTER | DDL 语句，返回执行结果 |

## 输出格式

- **JSON**（默认）：标准 JSON 数组格式
- **CSV**：逗号分隔值格式
- **TABLE**：终端友好的表格格式

## 多语句脚本处理

**重要**：query.js 不支持一次性执行多条 SQL 语句（以 `;` 分隔的脚本）。

**AI 操作方式**：
1. 将脚本分割为独立的单条 SQL 语句
2. 逐条调用 query.js 执行
3. 无依赖的语句可并行执行

**示例**：

原始脚本 `migration.sql`：
```sql
CREATE TABLE users (id INT PRIMARY KEY, name VARCHAR(100));
INSERT INTO users VALUES (1, 'Alice');
INSERT INTO users VALUES (2, 'Bob');
```

AI 执行方式：
```bash
# 1. 先执行 DDL（必须先完成）
node .opencode/skills/local-connector-mysql/scripts/query.js localhost root pass mydb -q "CREATE TABLE users (id INT PRIMARY KEY, name VARCHAR(100))"

# 2. 并行执行 INSERT（无依赖关系）
node .opencode/skills/local-connector-mysql/scripts/query.js localhost root pass mydb -q "INSERT INTO users VALUES (1, 'Alice')"
node .opencode/skills/local-connector-mysql/scripts/query.js localhost root pass mydb -q "INSERT INTO users VALUES (2, 'Bob')"
```

**执行顺序规则**：

| 场景 | 执行方式 |
|------|----------|
| DDL → DML（如 CREATE → INSERT） | 顺序执行，DDL 完成后再执行 DML |
| 多条独立的 INSERT/UPDATE/DELETE | 可并行执行 |
| 多条独立的 SELECT | 可并行执行 |
| 有外键依赖的表创建 | 顺序执行（先父表后子表） |

## 注意事项

- 密码包含特殊字符时请用引号包裹
- 敏感信息不应硬编码在脚本中
- 查询执行后自动关闭数据库连接
- 大量数据查询建议使用 LIMIT 限制结果集
- 依赖仅安装在 skill 目录内，不影响全局环境
- 存储过程、触发器、函数等复杂语句需单独处理，不支持 DELIMITER 语法
