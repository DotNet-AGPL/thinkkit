---
description: AI 数据库操作安全规范 - 生产库只生成 SQL；开发/测试库经用户授权可直接执行
alwaysApply: true
---

## 数据库操作安全规范

### 核心原则

1. **生产库禁止直接执行数据修改**
   - 只能生成 SQL 语句
   - 由用户手动执行

2. **开发 / 测试库：用户明确授权后可直接执行**
   - 本仓库开发库为 SQLite 文件：`java-service/data/thinkkit.db`（已 gitignore，可随时删除重建）
   - 直接执行：用 `sqlite` 客户端或 JDBC；删除 `thinkkit.db*` 后重启按 `db/init.sql` 重建系统表，业务表再执行 `java-service/sql/V*.sql`
   - 需要连外部 MySQL 时（其他项目/历史库），仍走 `local-skill-tools` 的 `db-mysql.exe`
   - 执行前先 `SELECT` 确认影响范围；执行后用 `SELECT COUNT(*)` 复核

3. **查询操作（SELECT）不受限制**
   - 可正常执行

### 操作流程

| 环境 | 流程 |
|------|------|
| 生产库 | 生成 SQL → 说明风险 → 等待用户确认 → **由用户执行** |
| 开发/测试库（已授权） | 生成 SQL → `SELECT` 预检 → 直接执行 → 结果复核 → 报告中给出执行前后的数据对比 |

### SQL 生成规范

```sql
-- 生成 SQL 示例
INSERT INTO table_name (column1, column2) VALUES (value1, value2);
UPDATE table_name SET column = value WHERE condition;
DELETE FROM table_name WHERE condition;
```

### 注意事项

- 使用表的全限定名（带前缀）
- 添加必要的 WHERE 条件防止误删
- 涉及多表操作时使用事务
- 大数据量操作考虑分批执行
- 禁止对生产库执行 `DROP` / `TRUNCATE` / 无条件 `UPDATE` / 无条件 `DELETE`
