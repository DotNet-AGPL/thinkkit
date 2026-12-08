using Domain.Common;

namespace Domain.Storage.Aggregates.SysFileAggregate;

/// <summary>文件仓库接口</summary>
public interface ISysFileRepository : IRepository<SysFile>
{
    /// <summary>按编码获取文件</summary>
    Task<SysFile?> GetByCodeAsync(string code);
}
