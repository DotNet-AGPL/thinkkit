using Domain.Common;

namespace Domain.Audit.Aggregates.OperationLogAggregate;

/// <summary>操作日志仓库接口</summary>
public interface IOperationLogRepository : IRepository<OperationLog>
{
    /// <summary>获取操作日志详情</summary>
    Task<List<OperationLogDetail>> GetDetailsAsync(long operationLogId);

    /// <summary>按编码获取当前版本日志</summary>
    Task<OperationLog?> GetByCodeAsync(string code);
}
