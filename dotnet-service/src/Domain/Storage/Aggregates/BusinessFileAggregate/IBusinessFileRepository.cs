using Domain.Common;

namespace Domain.Storage.Aggregates.BusinessFileAggregate;

/// <summary>业务文件仓库接口</summary>
public interface IBusinessFileRepository : IRepository<BusinessFile>
{
    /// <summary>按编码获取</summary>
    Task<BusinessFile?> GetByCodeAsync(string code);
}
