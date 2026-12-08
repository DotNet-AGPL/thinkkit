using Domain.Common;
using Domain.Notice.Aggregates.NoticeAggregate;
using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.Repositories.Notice
{
    using Notice = Domain.Notice.Aggregates.NoticeAggregate.Notice;

    /// <summary>系统公告仓库实现</summary>
    [Scoped(typeof(INoticeRepository))]
    public class NoticeRepository : RepositoryBase<Notice>, INoticeRepository
    {
        public NoticeRepository(AppDbContext dbContext) : base(dbContext)
        {
        }

        public Task<Notice?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);

        public async Task<bool> ExistsByCodeAsync(string code, string? excludeCode = null)
        {
            return await Entities.Current().AnyAsync(x => x.Code == code && (excludeCode == null || x.Code != excludeCode));
        }
    }
}
