using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Storage.Aggregates.SysFileAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.Storage;

/// <summary>文件仓库实现</summary>
[Scoped(typeof(ISysFileRepository))]
public class SysFileRepository : RepositoryBase<SysFile>, ISysFileRepository
{
    public SysFileRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    public Task<SysFile?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);
}

