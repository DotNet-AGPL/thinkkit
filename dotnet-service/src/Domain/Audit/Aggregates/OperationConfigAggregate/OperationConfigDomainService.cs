using Domain.Common;

namespace Domain.Audit.Aggregates.OperationConfigAggregate;

/// <summary>操作记录配置领域服务（表名唯一性）</summary>
[Scoped]
public class OperationConfigDomainService
{
    private readonly IOperationConfigRepository _repository;

    public OperationConfigDomainService(IOperationConfigRepository repository) => _repository = repository;

    /// <summary>校验：同一数据表只能存在一份配置</summary>
    public async Task EnsureTableNameUniqueAsync(string? tableName)
    {
        if (!string.IsNullOrEmpty(tableName) && await _repository.ExistsByTableNameAsync(tableName))
            throw new BusinessException(400, "该表已存在配置");
    }
}
