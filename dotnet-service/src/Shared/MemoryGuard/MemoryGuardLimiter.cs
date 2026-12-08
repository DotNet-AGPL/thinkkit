using System.Threading.RateLimiting;
using Microsoft.Extensions.Options;

namespace Shared.MemoryGuard;

/// <summary>
/// 内存守卫的准入闸门。正常态直接放行；降级态按许可计数，无许可立即失败（不排队）。
/// </summary>
public sealed class MemoryGuardLimiter : RateLimiter
{
    private readonly int _permitLimit;

    private int _mode;
    private int _inFlight;
    private long _rejected;

    public MemoryGuardLimiter(IOptions<MemoryGuardOptions> options)
    {
        _permitLimit = Math.Max(1, options.Value.DegradedPermitLimit);
    }

    public override TimeSpan? IdleDuration => null;

    /// <summary>降级态允许的并发上限。</summary>
    public int PermitLimit => _permitLimit;

    /// <summary>当前在飞请求数（仅降级态计数）。</summary>
    public int InFlight => Volatile.Read(ref _inFlight);

    /// <summary>累计拒绝请求数。</summary>
    public long TotalRejected => Interlocked.Read(ref _rejected);

    /// <summary>当前状态。</summary>
    public MemoryGuardMode Mode => (MemoryGuardMode)Volatile.Read(ref _mode);

    /// <summary>由监控器在状态切换时调用。</summary>
    public void SetMode(MemoryGuardMode mode) => Volatile.Write(ref _mode, (int)mode);

    public override RateLimiterStatistics? GetStatistics()
        => new()
        {
            CurrentAvailablePermits = Math.Max(0, _permitLimit - InFlight),
            CurrentQueuedCount = 0,
            TotalFailedLeases = TotalRejected,
            TotalSuccessfulLeases = 0
        };

    protected override RateLimitLease AttemptAcquireCore(int permitCount)
        => TryAcquire(permitCount);

    protected override ValueTask<RateLimitLease> AcquireAsyncCore(
        int permitCount,
        CancellationToken cancellationToken)
    {
        // 设计目标是无排队、快速失败。
        cancellationToken.ThrowIfCancellationRequested();
        return ValueTask.FromResult(TryAcquire(permitCount));
    }

    protected override void Dispose(bool disposing)
    {
        // 无内部资源需要释放。
    }

    private RateLimitLease TryAcquire(int permitCount)
    {
        if (permitCount <= 0)
        {
            throw new ArgumentOutOfRangeException(nameof(permitCount), permitCount,
                "Permit count must be greater than zero.");
        }

        if (Mode == MemoryGuardMode.Normal)
        {
            return NoopLease.Instance;
        }

        while (true)
        {
            var current = Volatile.Read(ref _inFlight);
            var next = current + permitCount;

            if (next > _permitLimit)
            {
                Interlocked.Increment(ref _rejected);
                return FailedLease.Instance;
            }

            if (Interlocked.CompareExchange(ref _inFlight, next, current) == current)
            {
                return new MemoryGuardLease(this, permitCount);
            }
        }
    }

    private void Release(int permitCount) => Interlocked.Add(ref _inFlight, -permitCount);

    private sealed class MemoryGuardLease : RateLimitLease
    {
        private static readonly string[] EmptyNames = Array.Empty<string>();

        private readonly MemoryGuardLimiter _owner;
        private readonly int _permitCount;
        private int _disposed;

        public MemoryGuardLease(MemoryGuardLimiter owner, int permitCount)
        {
            _owner = owner;
            _permitCount = permitCount;
        }

        public override bool IsAcquired => true;

        public override IEnumerable<string> MetadataNames => EmptyNames;

        public override bool TryGetMetadata(string metadataName, out object? metadata)
        {
            metadata = null;
            return false;
        }

        protected override void Dispose(bool disposing)
        {
            if (disposing && Interlocked.Exchange(ref _disposed, 1) == 0)
            {
                _owner.Release(_permitCount);
            }
        }
    }

    private sealed class NoopLease : RateLimitLease
    {
        public static readonly NoopLease Instance = new();

        private static readonly string[] EmptyNames = Array.Empty<string>();

        public override bool IsAcquired => true;

        public override IEnumerable<string> MetadataNames => EmptyNames;

        public override bool TryGetMetadata(string metadataName, out object? metadata)
        {
            metadata = null;
            return false;
        }

        protected override void Dispose(bool disposing)
        {
        }
    }

    private sealed class FailedLease : RateLimitLease
    {
        public static readonly FailedLease Instance = new();

        private static readonly string[] EmptyNames = Array.Empty<string>();

        public override bool IsAcquired => false;

        public override IEnumerable<string> MetadataNames => EmptyNames;

        public override bool TryGetMetadata(string metadataName, out object? metadata)
        {
            metadata = null;
            return false;
        }

        protected override void Dispose(bool disposing)
        {
        }
    }
}
