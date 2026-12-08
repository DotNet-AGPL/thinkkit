using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Storage.Aggregates.BusinessFileAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.Storage;

/// <summary>业务文件仓库实现</summary>
[Scoped(typeof(IBusinessFileRepository))]
public class BusinessFileRepository : RepositoryBase<BusinessFile>, IBusinessFileRepository
{
    public BusinessFileRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    public Task<BusinessFile?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);
}
