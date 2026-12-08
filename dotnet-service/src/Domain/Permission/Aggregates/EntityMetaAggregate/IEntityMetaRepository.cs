using Domain.Common;

namespace Domain.Permission.Aggregates.EntityMetaAggregate;

/// <summary>实体元数据仓库接口</summary>
public interface IEntityMetaRepository : IRepository<EntityMeta>
{
    /// <summary>获取所有实体</summary>
    Task<List<string>> GetAllEntitiesAsync();

    /// <summary>获取全部实体元数据</summary>
    Task<List<EntityMeta>> GetAllAsync();

    /// <summary>按表名获取列信息</summary>
    Task<List<EntityMeta>> GetByTableNameAsync(string tableName);

    /// <summary>按表名获取主键列</summary>
    Task<List<EntityMeta>> GetPrimaryKeysAsync(string tableName);
}
