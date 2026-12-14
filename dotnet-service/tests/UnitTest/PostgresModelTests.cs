using Infrastructure.Persistence;
using Microsoft.EntityFrameworkCore;

namespace UnitTest;

/// <summary>
/// 模型层数据库方言：部分唯一索引过滤器里的 deleted 条件必须按 provider 生成。
/// SQLite 用 <c>deleted = 0</c>，PostgreSQL 用 <c>deleted = FALSE</c>（bool 列）。
/// </summary>
public class PostgresModelTests
{
    private static AppDbContext CreateContext(bool postgres)
    {
        var builder = new DbContextOptionsBuilder<AppDbContext>();
        if (postgres)
        {
            builder.UseNpgsql("Host=localhost;Database=thinkkit_test;Username=postgres;Password=postgres");
        }
        else
        {
            builder.UseSqlite("Data Source=:memory:");
        }

        return new AppDbContext(builder.Options);
    }

    private static List<string> DeletedFilters(AppDbContext db) =>
        db.Model.GetEntityTypes()
            .SelectMany(t => t.GetIndexes())
            .Select(i => i.GetFilter())
            .Where(f => !string.IsNullOrEmpty(f)
                        && f.Contains("deleted", StringComparison.OrdinalIgnoreCase))
            .Select(f => f!)
            .ToList();

    [Fact]
    public void PostgresModel_UsesBooleanFalseInDeletedFilters()
    {
        using var db = CreateContext(postgres: true);
        var filters = DeletedFilters(db);

        Assert.NotEmpty(filters);
        Assert.All(filters, f => Assert.Contains("deleted = FALSE", f));
        Assert.DoesNotContain(filters, f => f.Contains("deleted = 0", StringComparison.OrdinalIgnoreCase));
    }

    [Fact]
    public void SqliteModel_KeepsIntegerZeroFilters()
    {
        using var db = CreateContext(postgres: false);
        var filters = DeletedFilters(db);

        Assert.NotEmpty(filters);
        Assert.All(filters, f => Assert.Contains("deleted = 0", f));
    }
}
