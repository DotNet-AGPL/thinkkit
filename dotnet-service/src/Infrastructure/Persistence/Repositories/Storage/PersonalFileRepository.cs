using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Storage.Aggregates.PersonalFileAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.Storage;

/// <summary>个人文件仓库实现</summary>
[Scoped(typeof(IPersonalFileRepository))]
public class PersonalFileRepository : RepositoryBase<PersonalFile>, IPersonalFileRepository
{
    public PersonalFileRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    public Task<PersonalFile?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);
}
