using Domain.Audit.Aggregates.OperationConfigAggregate;
using Domain.Common;
using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.Repositories.Audit;

/// <summary>操作配置仓库实现</summary>
[Scoped(typeof(IOperationConfigRepository))]
public class OperationConfigRepository : RepositoryBase<OperationConfig>, IOperationConfigRepository
{
    public OperationConfigRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    public async Task<bool> ExistsByTableNameAsync(string tableName)
    {
        return await Entities.Current().AnyAsync(c => c.TableName == tableName);
    }

    public Task<OperationConfig?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);
}
