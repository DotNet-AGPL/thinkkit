package com.thinkkit.sysModule.sysData;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysData.domain.DataAdminConstants;
import com.thinkkit.sysModule.sysData.domain.DataMasker;
import com.thinkkit.sysModule.sysData.domain.SqlGuard;
import com.thinkkit.sysModule.sysData.domain.SqlStatementKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 数据管理 SQL 守卫与脱敏规则（与 .NET DataGuardTests 对齐）。
 */
@DisplayName("数据管理 SQL 守卫")
class DataGuardTest {

    // ==================== 语句分类 ====================

    @Test
    @DisplayName("SELECT 为查询")
    void selectIsQuery() {
        var analysis = SqlGuard.analyze("SELECT * FROM sys_user");

        assertEquals(SqlStatementKind.QUERY, analysis.kind());
        assertEquals("SELECT", analysis.primaryKeyword());
    }

    @Test
    @DisplayName("WITH ... SELECT 为查询")
    void withSelectIsQuery() {
        var analysis = SqlGuard.analyze("WITH t AS (SELECT id FROM sys_user) SELECT * FROM t");

        assertEquals(SqlStatementKind.QUERY, analysis.kind());
    }

    @Test
    @DisplayName("WITH ... DELETE 被拒绝")
    void withDeleteIsBlocked() {
        var analysis = SqlGuard.analyze(
                "WITH t AS (SELECT id FROM sys_user) DELETE FROM sys_user WHERE id IN (SELECT id FROM t)");

        assertTrue(analysis.isBlocked());
        assertTrue(analysis.blockReason().contains("WITH"));
    }

    @Test
    @DisplayName("DDL / 系统语句被拒绝")
    void ddlIsBlocked() {
        List<String> statements = List.of(
                "DROP TABLE sys_user",
                "ALTER TABLE sys_user ADD COLUMN x TEXT",
                "CREATE TABLE x (id INTEGER)",
                "PRAGMA query_only = 1",
                "VACUUM INTO 'x.db'",
                "ATTACH DATABASE 'x.db' AS x",
                "REPLACE INTO sys_user (id) VALUES (1)");

        for (var sql : statements) {
            var analysis = SqlGuard.analyze(sql);
            assertTrue(analysis.isBlocked(), sql);
            assertFalse(analysis.blockReason() == null || analysis.blockReason().isBlank(), sql);
        }
    }

    @Test
    @DisplayName("多语句被拒绝")
    void multiStatementIsBlocked() {
        var analysis = SqlGuard.analyze("SELECT 1; SELECT 2");

        assertTrue(analysis.isBlocked());
        assertTrue(analysis.blockReason().contains("一条语句"));
    }

    @Test
    @DisplayName("字面量里的分号不算多语句")
    void semicolonInLiteralIsNotMultiStatement() {
        var analysis = SqlGuard.analyze("SELECT * FROM sys_notice WHERE title = 'a;b'");

        assertEquals(SqlStatementKind.QUERY, analysis.kind());
    }

    @Test
    @DisplayName("结尾分号允许")
    void trailingSemicolonIsAllowed() {
        assertEquals(SqlStatementKind.QUERY, SqlGuard.analyze("SELECT 1;").kind());
    }

    @Test
    @DisplayName("前导注释不影响分类")
    void leadingCommentDoesNotBreakClassification() {
        assertEquals(SqlStatementKind.QUERY, SqlGuard.analyze("-- 注释\nSELECT 1").kind());
    }

    // ==================== 写操作约束 ====================

    @Test
    @DisplayName("UPDATE 无 WHERE 被拒绝")
    void updateWithoutWhereIsRejected() {
        var ex = assertThrows(BusinessException.class,
                () -> SqlGuard.validate("UPDATE sys_user SET nickname = 'x'"));

        assertEquals(400, ex.getCode());
    }

    @Test
    @DisplayName("DELETE 无 WHERE 被拒绝")
    void deleteWithoutWhereIsRejected() {
        var ex = assertThrows(BusinessException.class,
                () -> SqlGuard.validate("DELETE FROM sys_user"));

        assertEquals(400, ex.getCode());
    }

    @Test
    @DisplayName("UPDATE 带 WHERE 为 DML")
    void updateWithWhereIsDml() {
        var analysis = SqlGuard.validate("UPDATE sys_user SET nickname = 'x' WHERE id = 1");

        assertEquals(SqlStatementKind.DML, analysis.kind());
        assertTrue(analysis.hasWhere());
    }

    @Test
    @DisplayName("INSERT 为 DML")
    void insertIsDml() {
        var analysis = SqlGuard.validate("INSERT INTO sys_notice (title) VALUES ('x')");

        assertEquals(SqlStatementKind.DML, analysis.kind());
    }

    @Test
    @DisplayName("字面量里的 WHERE 不算条件")
    void whereInLiteralDoesNotCount() {
        var ex = assertThrows(BusinessException.class,
                () -> SqlGuard.validate("UPDATE sys_user SET remark = 'WHERE id = 1'"));

        assertEquals(400, ex.getCode());
    }

    // ==================== 表名提取 ====================

    @Test
    @DisplayName("表名提取")
    void tablesAreExtracted() {
        assertEquals(List.of("sys_user"), SqlGuard.analyze("SELECT * FROM sys_user").tables());
        assertTrue(SqlGuard.analyze("DELETE FROM sys_notice WHERE id = 1").tables().contains("sys_notice"));
        assertTrue(SqlGuard.analyze("UPDATE sys_role SET name = 'x' WHERE id = 1").tables().contains("sys_role"));
        assertTrue(SqlGuard.analyze("INSERT INTO sys_post (name) VALUES ('x')").tables().contains("sys_post"));
    }

    // ==================== 脱敏 ====================

    @Test
    @DisplayName("敏感列脱敏")
    void sensitiveColumnIsMasked() {
        assertEquals(DataAdminConstants.MASK, DataMasker.display("password", "secret-hash"));
        assertEquals(DataAdminConstants.MASK, DataMasker.display("password_hash", "secret-hash"));
        assertEquals(DataAdminConstants.MASK, DataMasker.display("API_KEY", "sk-xxx"));
        assertEquals(DataAdminConstants.MASK, DataMasker.display("PasswordHash", "argon2id$..."));
        assertEquals(DataAdminConstants.MASK, DataMasker.display("security_stamp", "abc"));
    }

    @Test
    @DisplayName("超长文本截断")
    void longTextIsTruncated() {
        var text = "a".repeat(DataAdminConstants.MAX_CELL_LENGTH + 10);

        var display = DataMasker.display("remark", text);

        assertTrue(display.endsWith("…"));
        assertEquals(DataAdminConstants.MAX_CELL_LENGTH + 1, display.length());
    }

    @Test
    @DisplayName("BLOB 只显示长度")
    void blobIsSummarized() {
        assertEquals("<BLOB 16 bytes>", DataMasker.display("content", new byte[16]));
    }
}
