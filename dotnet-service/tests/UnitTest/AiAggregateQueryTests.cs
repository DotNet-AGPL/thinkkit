using Application.Ai.Tools;
using Application.Ai.Tools.Descriptors;
using Domain.Audit.Aggregates.OperationLogAggregate;
using Domain.Notice.Aggregates.NoticeAggregate;
using Domain.Identity.Aggregates.MenuAggregate;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Repositories.Audit;
using Infrastructure.Persistence.Repositories.Identity;
using Infrastructure.Persistence.Repositories.Notice;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.Extensions.DependencyInjection;

namespace UnitTest;

/// <summary>
/// AI 聚合查询：scope（current/all/asOf）、文本过滤、分组统计与安全护栏。
/// </summary>
public class AiAggregateQueryTests
{
    private static (ServiceProvider Provider, SqliteConnection Conn) BuildDb()
    {
        var conn = new SqliteConnection("DataSource=:memory:");
        conn.Open();

        var services = new ServiceCollection();
        services.AddSingleton<IMemoryCache>(new MemoryCache(new MemoryCacheOptions()));
        services.AddScoped<AppDbContext>(sp =>
        {
            var options = new DbContextOptionsBuilder<AppDbContext>().UseSqlite(conn).Options;
            return new AppDbContext(options);
        });

        var provider = services.BuildServiceProvider();
        using var scope = provider.CreateScope();
        scope.ServiceProvider.GetRequiredService<AppDbContext>().Database.EnsureCreated();

        return (provider, conn);
    }

    private static async Task SeedAsync(AppDbContext db)
    {
        var uid = Guid.NewGuid();

        db.Set<Notice>().AddRange(
            new Notice
            {
                Code = "N-1",
                Uid = uid,
                Title = "旧标题",
                ValidFrom = new DateTime(2026, 1, 1),
                ValidTo = new DateTime(2026, 6, 1),
                CreateTime = new DateTime(2026, 1, 1)
            },
            new Notice
            {
                Code = "N-1",
                Uid = uid,
                Title = "新标题",
                ValidFrom = new DateTime(2026, 6, 1),
                ValidTo = null,
                CreateTime = new DateTime(2026, 6, 1)
            },
            new Notice
            {
                Code = "N-2",
                Uid = Guid.NewGuid(),
                Title = "另一公告",
                ValidFrom = new DateTime(2026, 2, 1),
                ValidTo = null,
                CreateTime = new DateTime(2026, 2, 1)
            });

        await db.SaveChangesAsync();
    }

    /// <summary>建库 + 种子 + 查询对象（scope 需贴着测试用，避免上下文被提前释放）</summary>
    private static async Task<(IServiceScope Scope, NoticeQuery Query)> CreateAsync()
    {
        var (provider, _) = BuildDb();
        var scope = provider.CreateScope();
        var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
        await SeedAsync(db);
        return (scope, new NoticeQuery(new NoticeRepository(db)));
    }

    [Fact]
    public async Task CurrentScope_ReturnsOnlyCurrentVersions()
    {
        var (scope, query) = await CreateAsync();
        using (scope)
        {
            var result = await query.QueryAsync(new AggregateQueryRequest { Fields = ["code", "title"] }, 50);

            Assert.Equal(2, result.Count);
            Assert.DoesNotContain(result.Rows, row => Equals(row["title"], "旧标题"));
        }
    }

    [Fact]
    public async Task AsOf_ReturnsHistoricalVersion()
    {
        var (scope, query) = await CreateAsync();
        using (scope)
        {
            var result = await query.QueryAsync(new AggregateQueryRequest
            {
                Scope = "asOf",
                AsOf = new DateTime(2026, 3, 1),
                Filters = new Dictionary<string, string> { ["code"] = "N-1" },
                Fields = ["code", "title"]
            }, 50);

            Assert.Single(result.Rows);
            Assert.Equal("旧标题", result.Rows[0]["title"]);
        }
    }

    [Fact]
    public async Task AllScope_WithoutFilters_Throws()
    {
        var (scope, query) = await CreateAsync();
        using (scope)
        {
            await Assert.ThrowsAsync<QueryValidationException>(() =>
                query.QueryAsync(new AggregateQueryRequest { Scope = "all" }, 50));
        }
    }

    [Fact]
    public async Task ContainsFilter_MatchesPartially()
    {
        var (scope, query) = await CreateAsync();
        using (scope)
        {
            var result = await query.QueryAsync(new AggregateQueryRequest
            {
                Filters = new Dictionary<string, string> { ["title"] = "~标题" },
                Fields = ["code", "title"]
            }, 50);

            Assert.Single(result.Rows);
            Assert.Equal("新标题", result.Rows[0]["title"]);
        }
    }

    [Fact]
    public async Task GroupBy_CountsRowsPerGroup()
    {
        var (scope, query) = await CreateAsync();
        using (scope)
        {
            var result = await query.QueryAsync(new AggregateQueryRequest
            {
                GroupBy = "code",
                Metrics = ["count"],
                Fields = ["code"]
            }, 50);

            Assert.Equal("code", result.GroupBy);
            Assert.Contains(result.Rows, row => Equals(row["key"], "N-1") && Equals(row["count"], 1.0));
        }
    }

    /// <summary>sum 只认显式登记的 MetricFields（不再走 Expression.Compile）</summary>
    [Fact]
    public async Task Sum_UsesExplicitMetricFields()
    {
        var (provider, _) = BuildDb();
        using var scope = provider.CreateScope();
        var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();

        db.Set<OperationLog>().AddRange(
            new OperationLog
            {
                Code = "OPL-1", Uid = Guid.NewGuid(), OperationType = "QUERY", TargetTable = "sys_user",
                ResponseCode = 200, ValidFrom = new DateTime(2026, 1, 1), CreateTime = new DateTime(2026, 1, 1)
            },
            new OperationLog
            {
                Code = "OPL-2", Uid = Guid.NewGuid(), OperationType = "QUERY", TargetTable = "sys_user",
                ResponseCode = 500, ValidFrom = new DateTime(2026, 1, 1), CreateTime = new DateTime(2026, 1, 1)
            });
        await db.SaveChangesAsync();

        var query = new OperationLogQuery(new OperationLogRepository(db));
        var result = await query.QueryAsync(new AggregateQueryRequest
        {
            GroupBy = "targetTable",
            Metrics = ["count", "sum:responseCode"]
        }, 50);

        var row = Assert.Single(result.Rows);
        Assert.Equal("sys_user", row["key"]);
        Assert.Equal(2.0, row["count"]);
        Assert.Equal(700.0, row["sum:responseCode"]);
    }

    /// <summary>未登记的可求和字段给出明确错误与可用清单</summary>
    [Fact]
    public async Task Sum_UnregisteredField_ThrowsWithHint()
    {
        var (provider, _) = BuildDb();
        using var scope = provider.CreateScope();
        var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();

        db.Set<OperationLog>().Add(new OperationLog
        {
            Code = "OPL-1", Uid = Guid.NewGuid(), OperationType = "QUERY", TargetTable = "sys_user",
            ResponseCode = 200, ValidFrom = new DateTime(2026, 1, 1), CreateTime = new DateTime(2026, 1, 1)
        });
        await db.SaveChangesAsync();

        var query = new OperationLogQuery(new OperationLogRepository(db));
        var ex = await Assert.ThrowsAsync<QueryValidationException>(() =>
            query.QueryAsync(new AggregateQueryRequest
            {
                GroupBy = "targetTable",
                Metrics = ["sum:sort"]
            }, 50));

        Assert.Equal("UNSUPPORTED_METRIC", ex.Code);
        Assert.Contains("responseCode", ex.Hint);
    }

    [Fact]
    public async Task UnknownField_Throws()
    {
        var (scope, query) = await CreateAsync();
        using (scope)
        {
            var ex = await Assert.ThrowsAsync<QueryValidationException>(() =>
                query.QueryAsync(new AggregateQueryRequest
                {
                    Filters = new Dictionary<string, string> { ["password"] = "x" }
                }, 50));

            // 字段清单放在 Hint 里回显（工具描述里不再写死），模型据此自我纠正
            Assert.Equal("UNKNOWN_FILTER", ex.Code);
            Assert.Contains("password", ex.Message);
            Assert.Contains("title", ex.Hint);

            // 同时仍是 InvalidOperationException，兼容既有的失败契约
            Assert.IsAssignableFrom<InvalidOperationException>(ex);
        }
    }

    // ==================== 分页 / 去重 ====================

    [Fact]
    public async Task Paging_ReportsTotalAndHasMore()
    {
        var (scope, query) = await CreateAsync();
        using (scope)
        {
            var first = await query.QueryAsync(new AggregateQueryRequest
            {
                Fields = ["code"],
                OrderBy = "code",
                Limit = 1
            }, 50);

            Assert.Equal(1, first.Count);
            Assert.Equal(2, first.Total);
            Assert.Equal(0, first.Offset);
            Assert.True(first.HasMore);
            Assert.Equal("N-1", first.Rows[0]["code"]);

            var second = await query.QueryAsync(new AggregateQueryRequest
            {
                Fields = ["code"],
                OrderBy = "code",
                Limit = 1,
                Offset = 1
            }, 50);

            Assert.Equal("N-2", second.Rows[0]["code"]);
            Assert.False(second.HasMore);
            Assert.Equal(first.Total, second.Total);
        }
    }

    [Fact]
    public async Task Distinct_DeduplicatesByProjectedFields()
    {
        var (provider, _) = BuildDb();
        using var scope = provider.CreateScope();
        var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();

        db.Set<Menu>().AddRange(
            new Menu { Code = "M1", Name = "甲", MenuType = Menu.MenuTypeEnum.MENU, Path = "a", Status = true, Sort = 1 },
            new Menu { Code = "M2", Name = "乙", MenuType = Menu.MenuTypeEnum.MENU, Path = "b", Status = true, Sort = 2 },
            new Menu { Code = "D1", Name = "丙", MenuType = Menu.MenuTypeEnum.DIRECTORY, Path = "", Status = true, Sort = 3 });
        await db.SaveChangesAsync();

        var query = new MenuQuery(new MenuRepository(db));

        var all = await query.QueryAsync(new AggregateQueryRequest { Fields = ["menuType"] }, 50);
        Assert.Equal(3, all.Rows.Count);

        var distinct = await query.QueryAsync(new AggregateQueryRequest { Fields = ["menuType"], Distinct = true }, 50);
        Assert.Equal(2, distinct.Rows.Count);
        Assert.Equal(2, distinct.Total);
        Assert.False(distinct.HasMore);
    }

    // ==================== 枚举 / 布尔过滤 ====================

    private static async Task<(IServiceScope Scope, MenuQuery Query)> CreateMenuQueryAsync()
    {
        var (provider, _) = BuildDb();
        var scope = provider.CreateScope();
        var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();

        db.Set<Menu>().AddRange(
            new Menu
            {
                Code = "M1", Name = "智能助手", MenuType = Menu.MenuTypeEnum.MENU,
                Path = "ai/AiAssistant", Status = true, Sort = 1
            },
            new Menu
            {
                Code = "D1", Name = "目录", MenuType = Menu.MenuTypeEnum.DIRECTORY,
                Path = "", Status = false, Sort = 2
            });

        await db.SaveChangesAsync();
        return (scope, new MenuQuery(new MenuRepository(db)));
    }

    [Fact]
    public async Task EnumFilter_MatchesByName()
    {
        var (scope, query) = await CreateMenuQueryAsync();
        using (scope)
        {
            var result = await query.QueryAsync(new AggregateQueryRequest
            {
                Filters = new Dictionary<string, string> { ["menuType"] = "MENU" },
                Fields = ["code", "menuType"]
            }, 50);

            Assert.Single(result.Rows);
            Assert.Equal("M1", result.Rows[0]["code"]);
        }
    }

    [Fact]
    public async Task BoolFilter_MatchesFalse()
    {
        var (scope, query) = await CreateMenuQueryAsync();
        using (scope)
        {
            var result = await query.QueryAsync(new AggregateQueryRequest
            {
                Filters = new Dictionary<string, string> { ["status"] = "false" },
                Fields = ["code", "status"]
            }, 50);

            Assert.Single(result.Rows);
            Assert.Equal("D1", result.Rows[0]["code"]);
        }
    }
}
