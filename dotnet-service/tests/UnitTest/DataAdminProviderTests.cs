using Domain.Data;
using Domain.Data.Models;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Repositories.Data;
using Infrastructure.Persistence.Repositories.Permission;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;

namespace UnitTest;

/// <summary>
/// 数据管理双提供程序：PG 快照命名/DDL 推导，以及 SQLite 自省在参数化重构后的行为回归。
/// </summary>
public class DataAdminProviderTests
{
    // ==================== PG 快照命名 ====================

    [Fact]
    public void Snapshot_Name_RoundTrips()
    {
        var timestamp = new DateTime(2026, 12, 13, 9, 8, 7, 654);

        var name = PostgresSnapshotBackup.BuildSnapshotName("sys_user", timestamp);

        Assert.Equal("sys_user_20261213090807654", name);

        var parsed = PostgresSnapshotBackup.ParseSnapshotName(name);
        Assert.NotNull(parsed);
        Assert.Equal("sys_user", parsed!.Value.Table);
        Assert.Equal(timestamp, parsed.Value.Timestamp);
    }

    [Fact]
    public void Snapshot_Name_With_Underscore_Table_RoundTrips()
    {
        var name = PostgresSnapshotBackup.BuildSnapshotName(
            "sys_data_query_log", new DateTime(2026, 1, 2, 3, 4, 5, 6));

        var parsed = PostgresSnapshotBackup.ParseSnapshotName(name);

        Assert.NotNull(parsed);
        Assert.Equal("sys_data_query_log", parsed!.Value.Table);
    }

    [Theory]
    [InlineData("sys_user")]
    [InlineData("sys_user_2026")]
    [InlineData("sys_user_2026121309080765X")]
    [InlineData("_20261213090807654")]
    public void Non_Snapshot_Names_Are_Rejected(string name)
        => Assert.Null(PostgresSnapshotBackup.ParseSnapshotName(name));

    [Fact]
    public void Snapshot_Prefix_Is_Table_Name()
    {
        // 多张表同一时刻备份：前缀必须能区分表，清理时才不会互相删
        var timestamp = new DateTime(2026, 12, 13, 0, 0, 0, 1);
        var a = PostgresSnapshotBackup.BuildSnapshotName("sys_user", timestamp);
        var b = PostgresSnapshotBackup.BuildSnapshotName("sys_menu", timestamp);

        Assert.Equal("sys_user", PostgresSnapshotBackup.ParseSnapshotName(a)?.Table);
        Assert.Equal("sys_menu", PostgresSnapshotBackup.ParseSnapshotName(b)?.Table);
    }

    // ==================== PG DDL 推导 ====================

    [Fact]
    public void Postgres_Ddl_Is_Synthesized_From_Structure()
    {
        var columns = new List<TableColumn>
        {
            new() { Name = "id", DataType = "bigint", NotNull = true, IsPrimaryKey = true },
            new() { Name = "name", DataType = "character varying(50)", NotNull = true },
            new() { Name = "remark", DataType = "text", NotNull = false, DefaultValue = "'x'::text" }
        };

        var ddl = PostgresDbIntrospector.BuildDdl("public", "demo", columns);

        Assert.Contains("-- 由表结构推导", ddl);
        Assert.Contains("CREATE TABLE \"public\".\"demo\"", ddl);
        Assert.Contains("\"id\" bigint NOT NULL", ddl);
        Assert.Contains("\"name\" character varying(50) NOT NULL", ddl);
        Assert.Contains("\"remark\" text DEFAULT 'x'::text", ddl);
        Assert.Contains("PRIMARY KEY (\"id\")", ddl);
    }

    [Fact]
    public void Postgres_Ddl_Without_Primary_Key()
    {
        var columns = new List<TableColumn>
        {
            new() { Name = "k", DataType = "text", NotNull = false }
        };

        var ddl = PostgresDbIntrospector.BuildDdl("public", "demo", columns);

        Assert.DoesNotContain("PRIMARY KEY", ddl);
    }

    // ==================== SQLite 自省回归（@ 参数 + 脱敏 + SCD2） ====================

    [Fact]
    public async Task Sqlite_Introspector_Reads_Tables_Masks_And_Filters_By_Keyword()
    {
        using var connection = new SqliteConnection("DataSource=:memory:");
        await connection.OpenAsync();

        var options = new DbContextOptionsBuilder<AppDbContext>().UseSqlite(connection).Options;
        await using var dbContext = new AppDbContext(options);

        // 需要实体的完整库表（注释来自 sys_entity_meta）
        await dbContext.Database.EnsureCreatedAsync();

        await dbContext.Database.ExecuteSqlRawAsync("""
            CREATE TABLE demo_user (
                id INTEGER NOT NULL PRIMARY KEY,
                username TEXT NULL,
                password TEXT NULL,
                uid TEXT NOT NULL,
                valid_from TEXT NOT NULL,
                valid_to TEXT NULL
            );
            """);
        await dbContext.Database.ExecuteSqlRawAsync(
            "INSERT INTO demo_user (id, username, password, uid, valid_from, valid_to) " +
            "VALUES (1, 'alice', 'secret', 'u1', '2026-01-01', NULL);");
        await dbContext.Database.ExecuteSqlRawAsync(
            "INSERT INTO demo_user (id, username, password, uid, valid_from, valid_to) " +
            "VALUES (2, 'bob', 'secret2', 'u1', '2025-01-01', '2026-01-01');");

        var introspector = new SqliteDbIntrospector(dbContext, new EntityMetaRepository(dbContext));

        var tables = await introspector.GetTablesAsync();
        var demo = Assert.Single(tables, t => t.Name == "demo_user");
        Assert.True(demo.IsScd2);
        Assert.Equal(6, demo.ColumnCount);
        Assert.Equal(2, demo.RowCount);

        // 拉链表默认只看当前版本；关键字走参数化 LIKE
        var rows = await introspector.QueryRowsAsync(new TableRowsQuery
        {
            TableName = "demo_user",
            Page = 1,
            Size = 10,
            Keyword = "alice"
        });

        var row = Assert.Single(rows.Rows);
        Assert.Equal(1, rows.Total);
        Assert.Equal("alice", row["username"]);
        Assert.Equal(DataAdminConstants.Mask, row["password"]);
    }

    [Fact]
    public async Task Sqlite_Introspector_Rejects_Unknown_Table()
    {
        using var connection = new SqliteConnection("DataSource=:memory:");
        await connection.OpenAsync();

        var options = new DbContextOptionsBuilder<AppDbContext>().UseSqlite(connection).Options;
        await using var dbContext = new AppDbContext(options);

        var introspector = new SqliteDbIntrospector(dbContext, new EntityMetaRepository(dbContext));

        var ex = await Assert.ThrowsAsync<Domain.Common.BusinessException>(
            () => introspector.QueryRowsAsync(new TableRowsQuery { TableName = "not_exists" }));

        Assert.Equal(404, ex.Code);
    }

    // ==================== 提供程序守卫（不连库，只看 ProviderName） ====================

    [Fact]
    public async Task Postgres_Backup_Is_Noop_On_Sqlite_Context()
    {
        using var connection = new SqliteConnection("DataSource=:memory:");
        await connection.OpenAsync();
        var options = new DbContextOptionsBuilder<AppDbContext>().UseSqlite(connection).Options;
        await using var dbContext = new AppDbContext(options);

        var backup = new PostgresSnapshotBackup(dbContext);

        Assert.Null(await backup.BackupAsync(new[] { "sys_user" }));
    }

    [Fact]
    public async Task Postgres_Introspector_Rejects_Sqlite_Context()
    {
        using var connection = new SqliteConnection("DataSource=:memory:");
        await connection.OpenAsync();
        var options = new DbContextOptionsBuilder<AppDbContext>().UseSqlite(connection).Options;
        await using var dbContext = new AppDbContext(options);

        var introspector = new PostgresDbIntrospector(dbContext, new EntityMetaRepository(dbContext));

        var ex = await Assert.ThrowsAsync<Domain.Common.BusinessException>(() => introspector.GetTablesAsync());
        Assert.Equal(400, ex.Code);
    }

    [Fact]
    public async Task Sqlite_Backup_Is_Noop_On_Postgres_Context()
    {
        var options = new DbContextOptionsBuilder<AppDbContext>()
            .UseNpgsql("Host=localhost;Database=thinkkit;Username=postgres;Password=postgres")
            .Options;
        await using var dbContext = new AppDbContext(options);

        var backup = new SqliteVacuumBackup(dbContext);

        Assert.Null(await backup.BackupAsync(new[] { "sys_user" }));
    }

    [Fact]
    public async Task Sqlite_Introspector_Rejects_Postgres_Context()
    {
        var options = new DbContextOptionsBuilder<AppDbContext>()
            .UseNpgsql("Host=localhost;Database=thinkkit;Username=postgres;Password=postgres")
            .Options;
        await using var dbContext = new AppDbContext(options);

        var introspector = new SqliteDbIntrospector(dbContext, new EntityMetaRepository(dbContext));

        var ex = await Assert.ThrowsAsync<Domain.Common.BusinessException>(() => introspector.GetTablesAsync());
        Assert.Equal(400, ex.Code);
    }
}
