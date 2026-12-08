using Domain.Ai.Aggregates.AiChatLogAggregate;

namespace Infrastructure.Persistence.Repositories.Ai;

/// <summary>AI 对话记录仓库实现</summary>
[Scoped(typeof(IAiChatLogRepository))]
public class AiChatLogRepository : RepositoryBase<AiChatLog>, IAiChatLogRepository
{
    public AiChatLogRepository(AppDbContext dbContext) : base(dbContext)
    {
    }
}
