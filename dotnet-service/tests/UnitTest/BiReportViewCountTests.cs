using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.Extensions.DependencyInjection;
using Application.BI.BiReports.Vo;
using Domain.BI.Aggregates.BiReportAggregate;
using Domain.Common;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Repositories.BI;

namespace UnitTest;

/// <summary>报表查看次数 = 查看流水聚合（成功且非导出）；导出/失败不计入。</summary>
public class BiReportViewCountTests
{
    private static (ServiceProvider provider, SqliteConnection conn) Build()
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

    private static BiQueryHistory History(
        string code,
        DateTime start,
        bool isExport = false,
        BiQueryHistory.QueryResultEnum result = BiQueryHistory.QueryResultEnum.SUCCESS,
        int resultCount = 10,
        int executionTime = 5)
        => new()
        {
            ReportCode = code,
            ReportName = code,
            StartTime = start,
            EndTime = start.AddMilliseconds(executionTime),
            QueryUserCode = "U1",
            QueryUserName = "alice",
            QueryResult = result,
            ResultCount = resultCount,
            ExecutionTime = executionTime,
            IsExport = isExport
        };

    [Fact]
    public async Task ViewStats_CountsOnlySuccessAndNonExport()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var repo = new BiReportRepository(db);

            repo.Add(new BiReport { Code = "R1", ReportName = "报表1" });
            await db.SaveChangesAsync();

            var t0 = new DateTime(2026, 10, 20, 9, 0, 0);
            repo.AddHistory(History("R1", t0));
            repo.AddHistory(History("R1", t0.AddMinutes(10)));
            repo.AddHistory(History("R1", t0.AddMinutes(20), result: BiQueryHistory.QueryResultEnum.FAILED));
            repo.AddHistory(History("R1", t0.AddMinutes(30), isExport: true));
            await db.SaveChangesAsync();

            var stats = await repo.GetViewStatsAsync(new[] { "R1" });
            Assert.Equal(2L, stats["R1"].ViewCount);
            Assert.Equal(t0.AddMinutes(10), stats["R1"].LastViewTime);

            Assert.Equal(2L, await repo.CountViewAsync("R1"));
            Assert.Equal(1L, await repo.CountFailedAsync("R1"));
            Assert.Equal(1L, await repo.CountExportAsync("R1"));

            var (total, rows, avg) = await repo.GetViewSummaryAsync("R1");
            Assert.Equal(2L, total);
            Assert.Equal(20L, rows);
            Assert.Equal(5d, avg!.Value);
        }
    }

    [Fact]
    public async Task ViewStats_Batch_IsPerReport()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var repo = new BiReportRepository(db);

            repo.Add(new BiReport { Code = "R1", ReportName = "报表1" });
            repo.Add(new BiReport { Code = "R2", ReportName = "报表2" });
            await db.SaveChangesAsync();

            var t0 = new DateTime(2026, 10, 20, 9, 0, 0);
            repo.AddHistory(History("R1", t0));
            repo.AddHistory(History("R2", t0));
            repo.AddHistory(History("R2", t0.AddMinutes(1)));
            await db.SaveChangesAsync();

            var stats = await repo.GetViewStatsAsync(new[] { "R1", "R2" });
            Assert.Equal(1L, stats["R1"].ViewCount);
            Assert.Equal(2L, stats["R2"].ViewCount);
            Assert.Equal(t0.AddMinutes(1), stats["R2"].LastViewTime);
        }
    }

    [Fact]
    public async Task HistoryPaging_OrdersDesc_AndFilters()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var repo = new BiReportRepository(db);

            repo.Add(new BiReport { Code = "R1", ReportName = "报表1" });
            await db.SaveChangesAsync();

            var t0 = new DateTime(2026, 10, 20, 9, 0, 0);
            for (var i = 0; i < 5; i++)
                repo.AddHistory(History("R1", t0.AddMinutes(i)));
            repo.AddHistory(History("R1", t0.AddMinutes(10), isExport: true));
            await db.SaveChangesAsync();

            var page = await repo.GetHistoryPagedAsync("R1", 1, 3, null, null, null);
            Assert.Equal(6L, page.Total);
            Assert.Equal(3, page.Records.Count);
            Assert.Equal(t0.AddMinutes(10), page.Records[0].StartTime);   // 倒序

            var exportOnly = await repo.GetHistoryPagedAsync("R1", 1, 10, null, null, true);
            Assert.Equal(1L, exportOnly.Total);
            Assert.All(exportOnly.Records, h => Assert.True(h.IsExport));

            var range = await repo.GetHistoryPagedAsync("R1", 1, 10, t0.AddMinutes(2), t0.AddMinutes(4), null);
            Assert.Equal(2L, range.Total);                                  // 第 2、3 分钟
        }
    }

    [Fact]
    public void ReportVo_From_FillsAggregatedViewStats()
    {
        var last = new DateTime(2026, 10, 20, 10, 0, 0);
        var entity = new BiReport { Code = "R1", ReportName = "报表" };

        var manage = BiReportManageVo.ReportVo.From(entity, 7, last);
        Assert.Equal(7L, manage.ViewCount!.Value);
        Assert.Equal(last, manage.LastViewTime);

        var view = BiReportViewVo.ReportVo.From(entity, 9, last);
        Assert.Equal(9L, view.ViewCount!.Value);
        Assert.Equal(last, view.LastViewTime);
    }
}
