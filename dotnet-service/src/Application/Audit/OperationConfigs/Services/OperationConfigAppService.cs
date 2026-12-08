using Microsoft.EntityFrameworkCore;
using Application.Audit.OperationConfigs.Dto;
using Application.Audit.OperationConfigs.Vo;
using Domain.Audit.Aggregates.OperationConfigAggregate;
using Domain.Common;
using Domain.Permission.Aggregates.EntityMetaAggregate;

using Microsoft.AspNetCore.Http;
namespace Application.Audit.OperationConfigs.Services;

/// <summary>操作记录配置服务</summary>
[Scoped]
public class OperationConfigAppService
{
    private readonly IOperationConfigRepository _operationConfigRepository;
    private readonly IEntityMetaRepository _entityMetaRepository;
    private readonly OperationConfigDomainService _operationConfigDomainService;
    private readonly IUnitOfWork _unitOfWork;

    public OperationConfigAppService(
        IOperationConfigRepository operationConfigRepository,
        IEntityMetaRepository entityMetaRepository,
        OperationConfigDomainService operationConfigDomainService,
        IUnitOfWork unitOfWork)
    {
        _operationConfigRepository = operationConfigRepository;
        _entityMetaRepository = entityMetaRepository;
        _operationConfigDomainService = operationConfigDomainService;
        _unitOfWork = unitOfWork;
    }

    /// <summary>分页查询配置</summary>
    public async Task<PageResult<OperationConfigManageDto.ConfigDto>> GetPagedAsync(int page, int size, string? tableName)
    {
        size = Math.Min(size, 500);
        var query = _operationConfigRepository.GetQueryable().Current().Where(c => !c.Deleted);

        if (!string.IsNullOrEmpty(tableName))
            query = query.Where(c => c.TableName.Contains(tableName));

        var total = await query.CountAsync();
        var records = await query
            .OrderBy(c => c.TableSort)
            .Skip((page - 1) * size)
            .Take(size)
            .ToListAsync();

        return new PageResult<OperationConfigManageDto.ConfigDto>
        {
            Records = records.Select(OperationConfigManageDto.ConfigDto.From).ToList(),
            Total = total,
            Size = size,
            Current = page
        };
    }

    /// <summary>创建配置</summary>
    public async Task CreateAsync(OperationConfigManageDto.ConfigDto dto)
    {
        await _operationConfigDomainService.EnsureTableNameUniqueAsync(dto.TableName);

        var config = new OperationConfig();
        dto.ApplyTo(config);
        _operationConfigRepository.Add(config);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>更新配置</summary>
    public async Task UpdateAsync(string code, OperationConfigManageDto.ConfigDto dto)
    {
        var config = await _operationConfigRepository.GetByCodeAsync(code);
        if (config == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "配置不存在");

        var next = config.Copy();
        dto.ApplyTo(next);
        _operationConfigRepository.Update(config, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>删除配置</summary>
    public async Task DeleteAsync(string code)
    {
        var config = await _operationConfigRepository.GetByCodeAsync(code);
        if (config == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "配置不存在");

        _operationConfigRepository.Delete(config);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>切换拦截状态</summary>
    public async Task ToggleInterceptAsync(string code, bool enabled)
    {
        var config = await _operationConfigRepository.GetByCodeAsync(code);
        if (config == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "配置不存在");

        var next = config.Copy();
        next.InterceptEnabled = enabled;
        _operationConfigRepository.Update(config, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>获取可用实体列表</summary>
    public async Task<List<OperationConfigManageVo.EntityInfoVo>> GetAvailableEntitiesAsync()
    {
        var allMetas = await _entityMetaRepository.GetAllAsync();

        return allMetas
            .GroupBy(m => m.TableName)
            .Select(g => OperationConfigManageVo.EntityInfoVo.From(g.First()))
            .ToList();
    }

    /// <summary>获取表的字段列表</summary>
    public async Task<List<OperationConfigManageVo.FieldInfoVo>> GetTableFieldsAsync(string tableName)
    {
        var columns = await _entityMetaRepository.GetByTableNameAsync(tableName);

        return columns.Select(OperationConfigManageVo.FieldInfoVo.From).ToList();
    }

}
