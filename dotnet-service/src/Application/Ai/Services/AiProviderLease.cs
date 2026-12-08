using Application.Ai.Caching;
using Microsoft.Extensions.AI;

namespace Application.Ai.Services;

/// <summary>
/// 一次调用所占用的通道槽位（Dispose 时归还）。
/// </summary>
public sealed class AiProviderLease : IDisposable
{
    private int _disposed;

    internal AiProviderLease(AiProviderRuntime runtime, string? sessionKey)
    {
        Runtime = runtime;
        SessionKey = sessionKey;
    }

    internal AiProviderRuntime Runtime { get; }

    /// <summary>会话键（用于粘性）</summary>
    internal string? SessionKey { get; }

    /// <summary>通道配置</summary>
    public AiProviderSnapshot Provider => Runtime.Config;

    /// <summary>该通道的模型客户端</summary>
    public IChatClient Client => Runtime.Client;

    /// <inheritdoc />
    public void Dispose()
    {
        if (Interlocked.Exchange(ref _disposed, 1) == 1)
            return;

        try
        {
            Runtime.Gate.Release();
        }
        catch (SemaphoreFullException)
        {
            // 配置热更新后容量变小可能出现，忽略即可
        }
    }
}
