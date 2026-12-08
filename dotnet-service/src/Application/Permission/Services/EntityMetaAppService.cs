using Application.Permission.Vo;
using Domain.Common;
using Domain.Permission.Aggregates.EntityMetaAggregate;
using Microsoft.EntityFrameworkCore;

namespace Application.Permission.Services;

/// <summary>实体元数据服务（动态表单的字段来源）</summary>
[Scoped]
public class EntityMetaAppService
{
    private readonly IEntityMetaRepository _entityMetaRepository;

    public EntityMetaAppService(IEntityMetaRepository entityMetaRepository)
    {
        _entityMetaRepository = entityMetaRepository;
    }

    /// <summary>全部实体元数据</summary>
    public async Task<List<EntityMetaVo>> GetAllAsync()
    {
        var list = await _entityMetaRepository.GetQueryable().Current().ToListAsync();
        return list.Select(EntityMetaVo.From).ToList();
    }

    /// <summary>指定表的列元数据</summary>
    public async Task<List<EntityMetaVo>> GetTableColumnsAsync(string tableName)
    {
        var list = await _entityMetaRepository.GetByTableNameAsync(tableName);
        return list.Select(EntityMetaVo.From).ToList();
    }

    /// <summary>指定表的主键列</summary>
    public async Task<List<EntityMetaVo>> GetPrimaryKeysAsync(string tableName)
    {
        var list = await _entityMetaRepository.GetPrimaryKeysAsync(tableName);
        return list.Select(EntityMetaVo.From).ToList();
    }
}
