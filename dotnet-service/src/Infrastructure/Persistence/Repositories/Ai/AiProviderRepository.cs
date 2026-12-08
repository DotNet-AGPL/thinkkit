using Domain.Ai.Aggregates.AiProviderAggregate;

namespace Infrastructure.Persistence.Repositories.Ai;

/// <summary>AI 模型配置仓库实现</summary>
[Scoped(typeof(IAiProviderRepository))]
public class AiProviderRepository : RepositoryBase<AiProvider>, IAiProviderRepository
{
    public AiProviderRepository(AppDbContext dbContext) : base(dbContext)
    {
    }
}
