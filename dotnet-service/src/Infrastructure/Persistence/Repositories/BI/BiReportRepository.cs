using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.BI.Aggregates.BiReportAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.BI;

/// <summary>BI报表仓库实现</summary>
[Scoped(typeof(IBiReportRepository))]
public class BiReportRepository : RepositoryBase<BiReport>, IBiReportRepository
{
    public BiReportRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    private DbSet<BiQueryHistory> QueryHistories => _dbContext.Set<BiQueryHistory>();

    /// <summary>查看流水：当前版本、未删除、非导出、执行成功</summary>
    private IQueryable<BiQueryHistory> Views => QueryHistories.Current()
        .Where(h => !h.Deleted && !h.IsExport && h.QueryResult == BiQueryHistory.QueryResultEnum.SUCCESS);

    /// <summary>删除报表时级联：软删除其查询历史（子表）</summary>
    protected override void CascadeDeleteChildren(BiReport report)
    {
        foreach (var history in QueryHistories.Current().Where(h => h.ReportCode == report.Code).ToList())
            DeleteVersioned(history);
    }

    public void AddHistory(BiQueryHistory history)
    {
        AddVersioned(history);
    }

    public Task<BiReport?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);

    public async Task<bool> ExistsByCodeAsync(string code, string? excludeCode = null)
    {
        return await Entities.Current().AnyAsync(r => r.Code == code && (excludeCode == null || r.Code != excludeCode));
    }

    public async Task<Dictionary<string, (long ViewCount, DateTime? LastViewTime)>> GetViewStatsAsync(
        IReadOnlyCollection<string> reportCodes)
    {
        if (reportCodes.Count == 0)
            return new Dictionary<string, (long, DateTime?)>();

        var rows = await Views
            .Where(h => h.ReportCode != null && reportCodes.Contains(h.ReportCode!))
            .GroupBy(h => h.ReportCode!)
            .Select(g => new
            {
                Code = g.Key,
                ViewCount = g.LongCount(),
                LastViewTime = g.Max(h => (DateTime?)h.StartTime)
            })
            .ToListAsync();

        return rows.ToDictionary(r => r.Code, r => (r.ViewCount, r.LastViewTime));
    }

    public async Task<long> CountViewAsync(string reportCode, DateTime? start = null, DateTime? end = null)
    {
        var query = Views.Where(h => h.ReportCode == reportCode);
        if (start.HasValue) query = query.Where(h => h.StartTime >= start.Value);
        if (end.HasValue) query = query.Where(h => h.StartTime < end.Value);
        return await query.LongCountAsync();
    }

    public async Task<(long TotalCount, long TotalResultCount, double? AvgExecutionTime)> GetViewSummaryAsync(
        string reportCode, DateTime? start = null, DateTime? end = null)
    {
        var query = Views.Where(h => h.ReportCode == reportCode);
        if (start.HasValue) query = query.Where(h => h.StartTime >= start.Value);
        if (end.HasValue) query = query.Where(h => h.StartTime < end.Value);

        var totalCount = await query.LongCountAsync();
        var totalResultCount = await query.SumAsync(h => (long?)h.ResultCount) ?? 0L;
        var avgExecutionTime = await query.AverageAsync(h => (double?)h.ExecutionTime);

        return (totalCount, totalResultCount, avgExecutionTime);
    }

    public async Task<long> CountFailedAsync(string reportCode)
    {
        return await QueryHistories.Current()
            .Where(h => !h.Deleted && !h.IsExport && h.ReportCode == reportCode
                        && h.QueryResult != BiQueryHistory.QueryResultEnum.SUCCESS)
            .LongCountAsync();
    }

    public async Task<long> CountExportAsync(string reportCode)
    {
        return await QueryHistories.Current()
            .Where(h => !h.Deleted && h.IsExport && h.ReportCode == reportCode)
            .LongCountAsync();
    }

    public async Task<PageResult<BiQueryHistory>> GetHistoryPagedAsync(
        string reportCode, int page, int size, DateTime? start, DateTime? end, bool? isExport)
    {
        size = Math.Min(size, 200);

        var query = QueryHistories.Current().Where(h => !h.Deleted && h.ReportCode == reportCode);
        if (start.HasValue) query = query.Where(h => h.StartTime >= start.Value);
        if (end.HasValue) query = query.Where(h => h.StartTime < end.Value);
        if (isExport.HasValue) query = query.Where(h => h.IsExport == isExport.Value);

        var total = await query.LongCountAsync();
        var records = await query
            .OrderByDescending(h => h.StartTime)
            .ThenByDescending(h => h.Id)
            .Skip((page - 1) * size)
            .Take(size)
            .ToListAsync();

        return new PageResult<BiQueryHistory>
        {
            Records = records,
            Total = total,
            Size = size,
            Current = page
        };
    }
}
