using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Audit.Aggregates.OperationLogAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.Audit;

/// <summary>操作日志仓库实现</summary>
[Scoped(typeof(IOperationLogRepository))]
public class OperationLogRepository : RepositoryBase<OperationLog>, IOperationLogRepository
{
    public OperationLogRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    private DbSet<OperationLogDetail> Details => _dbContext.Set<OperationLogDetail>();

    public Task<OperationLog?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);

    public async Task<List<OperationLogDetail>> GetDetailsAsync(long operationLogId)
    {
        return await Details.Current()
            .Where(d => d.OperationLogId == operationLogId && !d.Deleted)
            .ToListAsync();
    }
}

