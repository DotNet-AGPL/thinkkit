using Domain.Common;
using Domain.Data.Aggregates.DataQueryLogAggregate;
using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.Repositories.Data;

/// <summary>数据管理执行日志仓库实现</summary>
[Scoped(typeof(IDataQueryLogRepository))]
public class DataQueryLogRepository : RepositoryBase<DataQueryLog>, IDataQueryLogRepository
{
    public DataQueryLogRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    /// <inheritdoc />
    public async Task<PageResult<DataQueryLog>> GetHistoryAsync(int page, int size)
    {
        page = Math.Max(1, page);
        size = Math.Clamp(size, 1, 100);

        var query = Entities.Current();
        var total = await query.CountAsync();
        var records = await query
            .OrderByDescending(x => x.Id)
            .Skip((page - 1) * size)
            .Take(size)
            .ToListAsync();

        return new PageResult<DataQueryLog>
        {
            Records = records,
            Total = total,
            Size = size,
            Current = page
        };
    }
}
