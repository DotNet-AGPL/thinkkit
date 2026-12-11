using Domain.Common;

namespace Domain.Data.Aggregates.DataQueryLogAggregate;

/// <summary>数据管理执行日志仓库</summary>
public interface IDataQueryLogRepository : IRepository<DataQueryLog>
{
    /// <summary>按时间倒序分页（执行历史）</summary>
    Task<PageResult<DataQueryLog>> GetHistoryAsync(int page, int size);
}
