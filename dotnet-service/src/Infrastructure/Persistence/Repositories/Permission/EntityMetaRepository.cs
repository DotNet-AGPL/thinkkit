using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Permission.Aggregates.EntityMetaAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.Permission;

/// <summary>实体元数据仓库实现</summary>
[Scoped(typeof(IEntityMetaRepository))]
public class EntityMetaRepository : RepositoryBase<EntityMeta>, IEntityMetaRepository
{
    public EntityMetaRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    public async Task<List<string>> GetAllEntitiesAsync()
    {
        return await Entities.Current()
            .Where(e => !e.Deleted)
            .Select(e => e.EntityClass!)
            .Distinct()
            .ToListAsync();
    }

    public async Task<List<EntityMeta>> GetAllAsync()
    {
        return await Entities.Current().Where(e => !e.Deleted).ToListAsync();
    }

    public async Task<List<EntityMeta>> GetByTableNameAsync(string tableName)
    {
        return await Entities.Current()
            .Where(e => e.TableName == tableName && !e.Deleted)
            .ToListAsync();
    }

    public async Task<List<EntityMeta>> GetPrimaryKeysAsync(string tableName)
    {
        return await Entities.Current()
            .Where(e => e.TableName == tableName && e.IsPrimaryKey && !e.Deleted)
            .ToListAsync();
    }
}

