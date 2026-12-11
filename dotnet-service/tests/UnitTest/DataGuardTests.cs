using Domain.Common;
using Domain.Data;

namespace UnitTest;

/// <summary>数据管理 SQL 守卫与脱敏规则</summary>
public class DataGuardTests
{
    // ==================== 语句分类 ====================

    [Fact]
    public void Select_Is_Query()
    {
        var analysis = SqlGuard.Analyze("SELECT * FROM sys_user");

        Assert.Equal(SqlStatementKind.Query, analysis.Kind);
        Assert.Equal("SELECT", analysis.PrimaryKeyword);
    }

    [Fact]
    public void With_Select_Is_Query()
    {
        var analysis = SqlGuard.Analyze("WITH t AS (SELECT id FROM sys_user) SELECT * FROM t");

        Assert.Equal(SqlStatementKind.Query, analysis.Kind);
    }

    [Fact]
    public void With_Delete_Is_Blocked()
    {
        var analysis = SqlGuard.Analyze("WITH t AS (SELECT id FROM sys_user) DELETE FROM sys_user WHERE id IN (SELECT id FROM t)");

        Assert.True(analysis.IsBlocked);
        Assert.Contains("WITH", analysis.BlockReason);
    }

    [Theory]
    [InlineData("DROP TABLE sys_user")]
    [InlineData("ALTER TABLE sys_user ADD COLUMN x TEXT")]
    [InlineData("CREATE TABLE x (id INTEGER)")]
    [InlineData("PRAGMA query_only = 1")]
    [InlineData("VACUUM INTO 'x.db'")]
    [InlineData("ATTACH DATABASE 'x.db' AS x")]
    [InlineData("REPLACE INTO sys_user (id) VALUES (1)")]
    public void Ddl_And_System_Statements_Are_Blocked(string sql)
    {
        var analysis = SqlGuard.Analyze(sql);

        Assert.True(analysis.IsBlocked);
        Assert.False(string.IsNullOrWhiteSpace(analysis.BlockReason));
    }

    [Fact]
    public void Multi_Statement_Is_Blocked()
    {
        var analysis = SqlGuard.Analyze("SELECT 1; SELECT 2");

        Assert.True(analysis.IsBlocked);
        Assert.Contains("一条语句", analysis.BlockReason);
    }

    [Fact]
    public void Semicolon_In_String_Literal_Is_Not_Multi_Statement()
    {
        var analysis = SqlGuard.Analyze("SELECT * FROM sys_notice WHERE title = 'a;b'");

        Assert.Equal(SqlStatementKind.Query, analysis.Kind);
    }

    [Fact]
    public void Trailing_Semicolon_Is_Allowed()
    {
        var analysis = SqlGuard.Analyze("SELECT 1;");

        Assert.Equal(SqlStatementKind.Query, analysis.Kind);
    }

    [Fact]
    public void Leading_Comment_Does_Not_Break_Classification()
    {
        var analysis = SqlGuard.Analyze("-- 注释\nSELECT 1");

        Assert.Equal(SqlStatementKind.Query, analysis.Kind);
    }

    // ==================== 写操作约束 ====================

    [Fact]
    public void Update_Without_Where_Is_Rejected()
    {
        var ex = Assert.Throws<BusinessException>(() => SqlGuard.Validate("UPDATE sys_user SET nickname = 'x'"));
        Assert.Equal(400, ex.Code);
    }

    [Fact]
    public void Delete_Without_Where_Is_Rejected()
    {
        var ex = Assert.Throws<BusinessException>(() => SqlGuard.Validate("DELETE FROM sys_user"));
        Assert.Equal(400, ex.Code);
    }

    [Fact]
    public void Update_With_Where_Is_Dml()
    {
        var analysis = SqlGuard.Validate("UPDATE sys_user SET nickname = 'x' WHERE id = 1");

        Assert.Equal(SqlStatementKind.Dml, analysis.Kind);
        Assert.True(analysis.HasWhere);
    }

    [Fact]
    public void Insert_Is_Dml()
    {
        var analysis = SqlGuard.Validate("INSERT INTO sys_notice (title) VALUES ('x')");

        Assert.Equal(SqlStatementKind.Dml, analysis.Kind);
    }

    [Fact]
    public void Where_In_String_Literal_Does_Not_Count()
    {
        // 字面量里的 WHERE 被剥离后，UPDATE 实际没有 WHERE
        var ex = Assert.Throws<BusinessException>(() =>
            SqlGuard.Validate("UPDATE sys_user SET remark = 'WHERE id = 1'"));
        Assert.Equal(400, ex.Code);
    }

    // ==================== 表名提取 ====================

    [Theory]
    [InlineData("SELECT * FROM sys_user", "sys_user")]
    [InlineData("DELETE FROM sys_notice WHERE id = 1", "sys_notice")]
    [InlineData("UPDATE sys_role SET name = 'x' WHERE id = 1", "sys_role")]
    [InlineData("INSERT INTO sys_post (name) VALUES ('x')", "sys_post")]
    public void Tables_Are_Extracted(string sql, string expected)
    {
        var analysis = SqlGuard.Analyze(sql);

        Assert.Contains(expected, analysis.Tables, StringComparer.OrdinalIgnoreCase);
    }

    // ==================== 脱敏 ====================

    [Fact]
    public void Sensitive_Column_Is_Masked()
    {
        Assert.Equal(DataAdminConstants.Mask, DataMasker.Display("password", "secret-hash"));
        Assert.Equal(DataAdminConstants.Mask, DataMasker.Display("API_KEY", "sk-xxx"));
        Assert.Equal(DataAdminConstants.Mask, DataMasker.Display("PasswordHash", "argon2id$..."));
        Assert.Equal(DataAdminConstants.Mask, DataMasker.Display("security_stamp", "abc"));
    }

    [Fact]
    public void Long_Text_Is_Truncated_For_Display()
    {
        var text = new string('a', DataAdminConstants.MaxCellLength + 10);

        var display = DataMasker.Display("remark", text) as string;

        Assert.NotNull(display);
        Assert.EndsWith("…", display);
        Assert.Equal(DataAdminConstants.MaxCellLength + 1, display!.Length);
    }

    [Fact]
    public void Long_Text_Is_Kept_When_Truncate_Disabled()
    {
        var text = new string('a', DataAdminConstants.MaxCellLength + 10);

        var display = DataMasker.Display("remark", text, truncate: false);

        Assert.Equal(text, display);
    }

    [Fact]
    public void Blob_Is_Summarized()
    {
        var display = DataMasker.Display("content", new byte[16]);

        Assert.Equal("<BLOB 16 bytes>", display);
    }
}
