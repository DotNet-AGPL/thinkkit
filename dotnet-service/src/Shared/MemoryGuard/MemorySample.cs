namespace Shared.MemoryGuard;

/// <summary>
/// 一次内存采样结果。
/// 容器口径下 <see cref="TotalBytes"/> 即 cgroup 上限；共享环境下它是整机可用内存。
/// </summary>
public readonly record struct MemorySample(
    string Source,
    long TotalBytes,
    long AvailableBytes,
    long UsageBytes,
    bool IsContainer,
    bool IsApproximate)
{
    /// <summary>
    /// 本进程可支配的内存：容器取 cgroup 上限，共享环境取“剩余可用 + 本进程已占用”。
    /// </summary>
    public long BudgetBytes => IsContainer
        ? TotalBytes
        : AvailableBytes + UsageBytes;

    /// <summary>本进程占用与可支配内存的比值，范围 0-1。</summary>
    public double Utilization
    {
        get
        {
            var budget = BudgetBytes;
            if (budget <= 0)
            {
                return 0;
            }

            var ratio = UsageBytes / (double)budget;
            if (double.IsNaN(ratio) || ratio <= 0)
            {
                return 0;
            }

            return ratio >= 1 ? 1 : ratio;
        }
    }

    /// <summary>采样值是否可用于决策。</summary>
    public bool IsValid => TotalBytes > 0 && AvailableBytes >= 0 && UsageBytes > 0;
}
