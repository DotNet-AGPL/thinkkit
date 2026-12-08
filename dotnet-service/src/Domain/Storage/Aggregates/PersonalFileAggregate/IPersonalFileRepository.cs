using Domain.Common;

namespace Domain.Storage.Aggregates.PersonalFileAggregate;

/// <summary>个人文件仓库接口</summary>
public interface IPersonalFileRepository : IRepository<PersonalFile>
{
    /// <summary>按编码获取</summary>
    Task<PersonalFile?> GetByCodeAsync(string code);
}
