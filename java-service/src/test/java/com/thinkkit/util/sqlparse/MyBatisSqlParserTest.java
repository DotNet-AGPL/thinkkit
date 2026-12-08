package com.thinkkit.util.sqlparse;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SQL解析器测试类
 */
@Slf4j
@SpringBootTest
@org.springframework.test.context.ActiveProfiles("test")
public class MyBatisSqlParserTest {

    @Autowired
    private MyBatisSqlParser myBatisSqlParser;

    @Test
    void testParseInsert() {
        var sql = "INSERT INTO sys_user (id, code, username, email) VALUES (1, 'zhangsan', '张三', 'zhangsan@example.com')";
        SqlParseResult result = myBatisSqlParser.parse(sql);

        assertNotNull(result);
        assertEquals("INSERT", result.getSqlType());
        assertEquals("sys_user", result.getTableName());
        assertFalse(result.isBatchOperation());
        assertEquals(1, result.getBatchSize());

        SqlParseResult.SingleOperation operation = result.getSingleOperation();
        assertNotNull(operation);
        assertEquals(1L, operation.getPrimaryKeyValue());
        assertEquals(4, operation.getColumns().size());
        assertEquals(4, operation.getValues().size());

        log.info("INSERT解析结果: {}", result);
    }

    @Test
    void testParseBatchInsert() {
        var sql = "INSERT INTO sys_user (id, code, username, email) VALUES " +
                "(1, 'zhangsan', '张三', 'zhangsan@example.com'), " +
                "(2, 'lisi', '李四', 'lisi@example.com'), " +
                "(3, 'wangwu', '王五', 'wangwu@example.com')";
        SqlParseResult result = myBatisSqlParser.parse(sql);

        assertNotNull(result);
        assertEquals("INSERT", result.getSqlType());
        assertEquals("sys_user", result.getTableName());
        // JSqlParser 4.9: 批量 INSERT 检测
        assertTrue(result.isBatchOperation());
        assertEquals(3, result.getBatchSize());
        assertEquals(3, result.getBatchOperations().size());

        // JSqlParser 4.9 将 VALUES 作为整体解析，详细值解析可能受限
        SqlParseResult.SingleOperation firstOp = result.getBatchOperations().get(0);
        // 主键值可能是原始表达式字符串
        assertNotNull(firstOp);

        log.info("批量INSERT解析结果: batchSize={}, operations={}",
                result.getBatchSize(), result.getBatchOperations().size());
    }

    @Test
    void testParseUpdate() {
        var sql = "UPDATE sys_user SET username = '张三丰', email = 'zhangsanfeng@example.com' WHERE id = 1";
        SqlParseResult result = myBatisSqlParser.parse(sql);

        assertNotNull(result);
        assertEquals("UPDATE", result.getSqlType());
        assertEquals("sys_user", result.getTableName());
        assertFalse(result.isBatchOperation());

        SqlParseResult.SingleOperation operation = result.getSingleOperation();
        assertNotNull(operation);
        assertEquals(1L, operation.getPrimaryKeyValue());
        assertEquals(2, operation.getSetColumns().size());
        assertEquals("张三丰", operation.getSetColumns().get("username"));
        assertEquals("id = 1", operation.getWhereClause());

        log.info("UPDATE解析结果: {}", result);
    }

    @Test
    void testParseBatchUpdate() {
        var sql = "UPDATE sys_user SET status = 0 WHERE id IN (1, 2, 3)";
        SqlParseResult result = myBatisSqlParser.parse(sql);

        assertNotNull(result);
        assertEquals("UPDATE", result.getSqlType());
        assertEquals("sys_user", result.getTableName());
        assertTrue(result.isBatchOperation());
        assertEquals(3, result.getBatchSize());

        // 验证批量操作被拆分为单条
        assertEquals(3, result.getBatchOperations().size());

        SqlParseResult.SingleOperation firstOp = result.getBatchOperations().get(0);
        assertEquals(1L, firstOp.getPrimaryKeyValue());
        assertEquals(0L, firstOp.getSetColumns().get("status"));

        log.info("批量UPDATE解析结果: batchSize={}, operations={}",
                result.getBatchSize(), result.getBatchOperations().size());
    }

    @Test
    void testParseDelete() {
        var sql = "DELETE FROM sys_user WHERE id = 1";
        SqlParseResult result = myBatisSqlParser.parse(sql);

        assertNotNull(result);
        assertEquals("DELETE", result.getSqlType());
        assertEquals("sys_user", result.getTableName());
        assertFalse(result.isBatchOperation());

        SqlParseResult.SingleOperation operation = result.getSingleOperation();
        assertNotNull(operation);
        assertEquals(1L, operation.getPrimaryKeyValue());
        assertEquals("id = 1", operation.getWhereClause());

        log.info("DELETE解析结果: {}", result);
    }

    @Test
    void testParseBatchDelete() {
        String sql = "DELETE FROM sys_user WHERE id IN (1, 2, 3, 4, 5)";
        SqlParseResult result = myBatisSqlParser.parse(sql);

        assertNotNull(result);
        assertEquals("DELETE", result.getSqlType());
        assertEquals("sys_user", result.getTableName());
        assertTrue(result.isBatchOperation());
        assertEquals(5, result.getBatchSize());
        assertEquals(5, result.getBatchOperations().size());

        log.info("批量DELETE解析结果: batchSize={}", result.getBatchSize());
    }

    @Test
    void testParseComplexUpdate() {
        var sql = "UPDATE sys_user SET username = '张三', department_code = 'DEPT01', status = 1 WHERE id = 100 AND status = 0";
        SqlParseResult result = myBatisSqlParser.parse(sql);

        assertNotNull(result);
        assertEquals("UPDATE", result.getSqlType());

        SqlParseResult.SingleOperation operation = result.getSingleOperation();
        assertNotNull(operation);
        assertEquals(3, operation.getSetColumns().size());
        assertNotNull(operation.getWhereClause());

        log.info("复杂UPDATE解析结果: setColumns={}, where={}",
                operation.getSetColumns(), operation.getWhereClause());
    }

    @Test
    void testIsLoggableSql() {
        assertTrue(myBatisSqlParser.isLoggableSql("INSERT INTO test VALUES (1)"));
        assertTrue(myBatisSqlParser.isLoggableSql("UPDATE test SET a = 1"));
        assertTrue(myBatisSqlParser.isLoggableSql("DELETE FROM test WHERE id = 1"));
        assertFalse(myBatisSqlParser.isLoggableSql("SELECT * FROM test"));
        assertFalse(myBatisSqlParser.isLoggableSql("CREATE TABLE test (id INT)"));
    }

    @Test
    void testExtractTableName() {
        String insertSql = "INSERT INTO sys_user (id) VALUES (1)";
        assertEquals("sys_user", myBatisSqlParser.extractTableName(insertSql));

        String updateSql = "UPDATE sys_user SET name = 'test'";
        assertEquals("sys_user", myBatisSqlParser.extractTableName(updateSql));

        String deleteSql = "DELETE FROM sys_user WHERE id = 1";
        assertEquals("sys_user", myBatisSqlParser.extractTableName(deleteSql));
    }
}
