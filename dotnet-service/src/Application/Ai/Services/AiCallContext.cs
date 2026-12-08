using Application.Ai.Caching;

namespace Application.Ai.Services;

/// <summary>
/// 当前 AI 调用的上下文（供调度层回写“实际用了哪个通道”）。
/// <para>与会话标识一样用 <see cref="AsyncLocal{T}"/>：调用链向下传递，同一次请求共享同一个 Trace 对象。</para>
/// </summary>
public static class AiCallContext
{
    private static readonly AsyncLocal<AiCallTrace?> CurrentTrace = new();

    /// <summary>当前调用的追踪对象（未设置时为 null）</summary>
    public static AiCallTrace? Current => CurrentTrace.Value;

    /// <summary>为当前异步流设置追踪对象，Dispose 时恢复原值</summary>
    public static IDisposable Begin(AiCallTrace trace)
    {
        var previous = CurrentTrace.Value;
        CurrentTrace.Value = trace;
        return new Scope(previous);
    }

    private sealed class Scope(AiCallTrace? previous) : IDisposable
    {
        public void Dispose() => CurrentTrace.Value = previous;
    }
}

/// <summary>一次提问的调用追踪（通道选择结果 + 排队/首次取号回调）</summary>
public sealed class AiCallTrace
{
    private int _queued;
    private int _acquired;

    /// <summary>会话键（用于通道粘性；可为空）</summary>
    public string? SessionKey { get; init; }

    /// <summary>开始排队时的回调（仅触发一次）</summary>
    public Action? OnQueued { get; init; }

    /// <summary>首次拿到通道时的回调（用于启动超时计时，排队时间不计入）</summary>
    public Action? OnAcquired { get; init; }

    /// <summary>实际使用的通道编码</summary>
    public string? ProviderCode { get; private set; }

    /// <summary>实际使用的模型标识</summary>
    public string? Model { get; private set; }

    /// <summary>记录本次调用命中的通道（并发安全，可被多次调用）</summary>
    public void Use(AiProviderSnapshot provider)
    {
        ProviderCode = provider.Code;
        Model = provider.Model;

        if (Interlocked.Exchange(ref _acquired, 1) == 0)
            OnAcquired?.Invoke();
    }

    /// <summary>通知开始排队（仅触发一次）</summary>
    public void NotifyQueued()
    {
        if (Interlocked.Exchange(ref _queued, 1) == 0)
            OnQueued?.Invoke();
    }
}
