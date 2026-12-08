namespace Shared.MemoryGuard;

/// <summary>内存守卫状态。</summary>
public enum MemoryGuardMode
{
    /// <summary>正常：不限制并发。</summary>
    Normal = 0,

    /// <summary>降级：并发限制为 <see cref="MemoryGuardOptions.DegradedPermitLimit"/>。</summary>
    Degraded = 1
}

/// <summary>一次状态机决策结果。</summary>
public readonly record struct MemoryGuardDecision(
    MemoryGuardMode Mode,
    bool Changed,
    string Reason,
    DateTimeOffset? BelowThresholdSince);

/// <summary>
/// 纯函数状态机：只看利用率与剩余可用内存，带迟滞与最短恢复保持时间。
/// </summary>
public static class MemoryGuardStateMachine
{
    /// <summary>恢复条件需持续满足的时长。</summary>
    public static readonly TimeSpan RecoveryHoldDuration = TimeSpan.FromSeconds(10);

    /// <summary>恢复时要求剩余内存达到下限的倍数，避免在阈值上抖动。</summary>
    public const double RecoveryAvailableFactor = 1.5;

    /// <summary>
    /// 绝对余量下限：min(512 MiB, max(128 MiB, 总量 × 2%))。
    /// 用于覆盖“本进程很小、但整机即将耗尽”的情况。
    /// </summary>
    public static long ComputeMinimumAvailableBytes(long totalBytes)
    {
        if (totalBytes <= 0)
        {
            return 128L * 1024 * 1024;
        }

        var ratio = (long)Math.Ceiling(totalBytes * 0.02);
        return Math.Clamp(ratio, 128L * 1024 * 1024, 512L * 1024 * 1024);
    }

    public static MemoryGuardDecision Evaluate(
        MemoryGuardOptions options,
        double utilization,
        long availableBytes,
        long totalBytes,
        MemoryGuardMode currentMode,
        DateTimeOffset now,
        DateTimeOffset? belowThresholdSince)
    {
        var minimumAvailable = ComputeMinimumAvailableBytes(totalBytes);
        var utilizationHigh = utilization >= options.HighWatermark;
        var availableLow = availableBytes < minimumAvailable;

        if (currentMode == MemoryGuardMode.Normal)
        {
            if (!utilizationHigh && !availableLow)
            {
                return new MemoryGuardDecision(
                    MemoryGuardMode.Normal,
                    Changed: false,
                    "normal",
                    BelowThresholdSince: null);
            }

            return new MemoryGuardDecision(
                MemoryGuardMode.Degraded,
                Changed: true,
                DegradeReason(utilizationHigh, availableLow),
                BelowThresholdSince: null);
        }

        var recoveryAvailable = (long)Math.Ceiling(minimumAvailable * RecoveryAvailableFactor);
        var canRecover = utilization <= options.LowWatermark && availableBytes >= recoveryAvailable;
        if (!canRecover)
        {
            return new MemoryGuardDecision(
                MemoryGuardMode.Degraded,
                Changed: false,
                "degraded",
                BelowThresholdSince: null);
        }

        var since = belowThresholdSince ?? now;
        if (now - since < RecoveryHoldDuration)
        {
            return new MemoryGuardDecision(
                MemoryGuardMode.Degraded,
                Changed: false,
                "recovery-holding",
                since);
        }

        return new MemoryGuardDecision(
            MemoryGuardMode.Normal,
            Changed: true,
            "recovered",
            BelowThresholdSince: null);
    }

    private static string DegradeReason(bool utilizationHigh, bool availableLow)
        => utilizationHigh && availableLow
            ? "utilization-and-available-high"
            : utilizationHigh
                ? "utilization-high"
                : "available-low";
}
