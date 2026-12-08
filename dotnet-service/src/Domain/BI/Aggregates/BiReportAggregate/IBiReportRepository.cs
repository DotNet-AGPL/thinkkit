using Domain.Common;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI报表仓库接口</summary>
public interface IBiReportRepository : IRepository<BiReport>
{
    /// <summary>按编码获取报表</summary>
    Task<BiReport?> GetByCodeAsync(string code);

    /// <summary>检查编码是否存在</summary>
    Task<bool> ExistsByCodeAsync(string code, string? excludeCode = null);

    /// <summary>批量统计查看流水（成功且非导出）：次数 + 最后查看时间</summary>
    Task<Dictionary<string, (long ViewCount, DateTime? LastViewTime)>> GetViewStatsAsync(IReadOnlyCollection<string> reportCodes);

    /// <summary>统计查看次数（成功且非导出）</summary>
    Task<long> CountViewAsync(string reportCode, DateTime? start = null, DateTime? end = null);

    /// <summary>查看流水聚合（成功且非导出）：次数、结果行数合计、平均执行耗时</summary>
    Task<(long TotalCount, long TotalResultCount, double? AvgExecutionTime)> GetViewSummaryAsync(string reportCode, DateTime? start = null, DateTime? end = null);

    /// <summary>统计失败次数（非导出）</summary>
    Task<long> CountFailedAsync(string reportCode);

    /// <summary>统计导出次数</summary>
    Task<long> CountExportAsync(string reportCode);

    /// <summary>查看/导出流水分页（按开始时间倒序）</summary>
    Task<PageResult<BiQueryHistory>> GetHistoryPagedAsync(string reportCode, int page, int size, DateTime? start, DateTime? end, bool? isExport);

    /// <summary>新增查询历史</summary>
    void AddHistory(BiQueryHistory history);
}
