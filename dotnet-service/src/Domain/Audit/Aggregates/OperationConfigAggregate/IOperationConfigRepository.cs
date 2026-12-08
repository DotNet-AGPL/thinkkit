using Domain.Common;

namespace Domain.Audit.Aggregates.OperationConfigAggregate;

/// <summary>操作配置仓库接口</summary>
public interface IOperationConfigRepository : IRepository<OperationConfig>
{
    /// <summary>检查表名是否存在</summary>
    Task<bool> ExistsByTableNameAsync(string tableName);

    /// <summary>按编码获取当前版本配置</summary>
    Task<OperationConfig?> GetByCodeAsync(string code);
}
