using Domain.Ai.Aggregates.AiConversationAggregate;

namespace Infrastructure.Persistence.Repositories.Ai;

/// <summary>AI 会话仓库实现</summary>
[Scoped(typeof(IAiConversationRepository))]
public class AiConversationRepository : RepositoryBase<AiConversation>, IAiConversationRepository
{
    public AiConversationRepository(AppDbContext dbContext) : base(dbContext)
    {
    }
}