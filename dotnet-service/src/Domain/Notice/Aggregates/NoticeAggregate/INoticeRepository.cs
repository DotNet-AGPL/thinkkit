using Domain.Common;

namespace Domain.Notice.Aggregates.NoticeAggregate;

/// <summary>系统公告仓库接口</summary>
public interface INoticeRepository : IRepository<Notice>
{
    /// <summary>按编码获取</summary>
    Task<Notice?> GetByCodeAsync(string code);

    /// <summary>编码唯一性校验</summary>
    Task<bool> ExistsByCodeAsync(string code, string? excludeCode = null);
}
