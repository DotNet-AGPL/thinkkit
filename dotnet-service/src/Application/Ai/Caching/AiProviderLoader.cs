using Domain.Ai.Aggregates.AiProviderAggregate;
using Domain.Common;
using Microsoft.EntityFrameworkCore;

namespace Application.Ai.Caching;

/// <summary>从库加载 AI 模型配置并刷新静态缓存（三种触发点共用：启动预热 / 配置变更通知 / 手动刷新）</summary>
public static class AiProviderLoader
{
    /// <summary>查库并替换缓存</summary>
    public static async Task LoadAsync(IAiProviderRepository repository, CancellationToken cancellationToken = default)
    {
        var rows = await repository.GetQueryable()
            .Current()
            .Where(x => !x.Deleted)
            .ToListAsync(cancellationToken);

        AiProviderCache.Replace(rows.Select(ToSnapshot));
    }

    /// <summary>实体 → 快照</summary>
    public static AiProviderSnapshot ToSnapshot(AiProvider entity) => new()
    {
        Code = entity.Code,
        Name = entity.Name,
        SessionHeader = entity.SessionHeader,
        BaseUrl = entity.BaseUrl,
        Model = entity.Model,
        ApiKey = entity.ApiKey,
        MaxConcurrency = entity.MaxConcurrency,
        HitRate = entity.HitRate,
        MaxOutputTokens = entity.MaxOutputTokens,
        CooldownSeconds = entity.CooldownSeconds,
        ExtraHeaders = entity.ExtraHeaders,
        Enabled = entity.Enabled
    };
}
