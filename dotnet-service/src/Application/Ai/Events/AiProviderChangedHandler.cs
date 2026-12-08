using Application.Ai.Caching;
using Domain.Ai.Aggregates.AiProviderAggregate;
using Mediator;
using Microsoft.Extensions.Logging;

namespace Application.Ai.Events;

/// <summary>
/// 配置变更后刷新静态缓存。
/// <para>异常在此吞掉：刷新失败只意味着新配置暂不生效，不应让管理员的保存操作报错。</para>
/// </summary>
public sealed class AiProviderChangedHandler(
    IAiProviderRepository repository,
    ILogger<AiProviderChangedHandler> logger)
    : INotificationHandler<AiProviderChangedNotification>
{
    /// <inheritdoc />
    public async ValueTask Handle(AiProviderChangedNotification notification, CancellationToken cancellationToken)
    {
        try
        {
            await AiProviderLoader.LoadAsync(repository, cancellationToken);
            logger.LogDebug("AI 模型配置缓存已刷新 code={Code} action={Action}", notification.Code, notification.Action);
        }
        catch (Exception ex)
        {
            logger.LogError(ex, "AI 模型配置缓存刷新失败 code={Code}", notification.Code);
        }
    }
}
