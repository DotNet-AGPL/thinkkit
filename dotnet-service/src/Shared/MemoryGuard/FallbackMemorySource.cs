using Microsoft.Extensions.Logging;

namespace Shared.MemoryGuard;

/// <summary>
/// 平台取数失败时自动回退到托管实现，并对回退本身做限频告警。
/// </summary>
public sealed class FallbackMemorySource : IAvailableMemorySource
{
    private static readonly TimeSpan WarningInterval = TimeSpan.FromMinutes(1);

    private readonly IAvailableMemorySource _primary;
    private readonly IAvailableMemorySource _fallback;
    private readonly ILogger<FallbackMemorySource> _logger;

    private long _lastWarningTicks;

    public FallbackMemorySource(
        IAvailableMemorySource primary,
        IAvailableMemorySource fallback,
        ILogger<FallbackMemorySource> logger)
    {
        _primary = primary;
        _fallback = fallback;
        _logger = logger;
    }

    public string Name => _primary.Name;

    public bool TryRead(out MemorySample sample)
    {
        if (_primary.TryRead(out sample))
        {
            return true;
        }

        if (!_fallback.TryRead(out sample))
        {
            return false;
        }

        WarnFallback();
        return true;
    }

    private void WarnFallback()
    {
        var now = DateTimeOffset.UtcNow.UtcTicks;
        var last = Interlocked.Read(ref _lastWarningTicks);
        if (now - last < WarningInterval.Ticks)
        {
            return;
        }

        if (Interlocked.CompareExchange(ref _lastWarningTicks, now, last) != last)
        {
            return;
        }

        _logger.LogWarning(
            "内存守卫平台取数失败，已回退到 {Fallback}（数值为近似值）",
            _fallback.Name);
    }
}
