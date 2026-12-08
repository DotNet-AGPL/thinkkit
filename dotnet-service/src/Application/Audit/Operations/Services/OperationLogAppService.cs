using Microsoft.EntityFrameworkCore;
using Application.Audit.Operations.Vo;
using Domain.Audit.Aggregates.OperationLogAggregate;
using Domain.Common;

namespace Application.Audit.Operations.Services;

/// <summary>操作日志服务</summary>
[Scoped]
public class OperationLogAppService
{
    private readonly IOperationLogRepository _operationLogRepository;
    private readonly IUnitOfWork _unitOfWork;

    public OperationLogAppService(IOperationLogRepository operationLogRepository, IUnitOfWork unitOfWork)
    {
        _operationLogRepository = operationLogRepository;
        _unitOfWork = unitOfWork;
    }

    /// <summary>分页查询操作日志</summary>
    public async Task<PageResult<OperationLogManageVo.LogVo>> GetPagedAsync(int page, int size, string? operationType, string? targetTable, string? operatorCode, DateTime? startTime, DateTime? endTime, string? keyword)
    {
        size = Math.Min(size, 500);
        var query = _operationLogRepository.GetQueryable().Current().Where(l => !l.Deleted);

        if (!string.IsNullOrEmpty(operationType))
            query = query.Where(l => l.OperationType == operationType);
        if (!string.IsNullOrEmpty(targetTable))
            query = query.Where(l => l.TargetTable == targetTable);
        if (!string.IsNullOrEmpty(operatorCode))
            query = query.Where(l => l.OperatorCode == operatorCode);
        if (startTime.HasValue)
            query = query.Where(l => l.CreateTime >= startTime.Value);
        if (endTime.HasValue)
            query = query.Where(l => l.CreateTime <= endTime.Value);
        if (!string.IsNullOrEmpty(keyword))
            query = query.Where(l => (l.TargetRecordId != null && l.TargetRecordId.Contains(keyword))
                || (l.OperationDesc != null && l.OperationDesc.Contains(keyword)));

        var total = await query.CountAsync();
        var records = await query
            .OrderByDescending(l => l.CreateTime)
            .Skip((page - 1) * size)
            .Take(size)
            .ToListAsync();

        return new PageResult<OperationLogManageVo.LogVo>
        {
            Records = records.Select(OperationLogManageVo.LogVo.From).ToList(),
            Total = total,
            Size = size,
            Current = page
        };
    }

    /// <summary>获取操作日志详情（含变更详情）</summary>
    public async Task<OperationLogManageVo.DetailResponseVo?> GetDetailAsync(string code)
    {
        var operationLog = await _operationLogRepository.GetByCodeAsync(code);
        if (operationLog == null)
            return null;

        var details = await _operationLogRepository.GetDetailsAsync(operationLog.Id);

        return new OperationLogManageVo.DetailResponseVo
        {
            OperationLog = OperationLogManageVo.LogVo.From(operationLog),
            ChangeDetails = details.Select(OperationLogManageVo.DetailVo.From).ToList()
        };
    }

    /// <summary>获取操作类型列表</summary>
    public Task<List<OperationLogManageVo.TypeOptionVo>> GetOperationTypesAsync()
    {
        return Task.FromResult(new List<OperationLogManageVo.TypeOptionVo>
        {
            new() { Value = "INSERT", Label = "创建" },
            new() { Value = "UPDATE", Label = "更新" },
            new() { Value = "DELETE", Label = "删除" }
        });
    }
}
