using System.Diagnostics;

namespace Shared.MemoryGuard;

/// <summary>
/// 托管兜底取数。注意：<c>GCMemoryInfo.MemoryLoadBytes</c> 只在 GC 发生时刷新，
/// 因此该实现只作为平台取数失败后的近似值，不作为常规主信号。
/// </summary>
public sealed class ManagedFallbackMemorySource : IAvailableMemorySource
{
    public string Name => "managed-gc-fallback";

    public bool TryRead(out MemorySample sample)
    {
        sample = default;

        var info = GC.GetGCMemoryInfo();
        var total = info.TotalAvailableMemoryBytes;
        if (total <= 0)
        {
            return false;
        }

        var load = info.MemoryLoadBytes;
        var available = load > 0 && load < total ? total - load : total;

        var usage = GetCurrentProcessUsageBytes();
        if (usage <= 0)
        {
            return false;
        }

        sample = new MemorySample(
            Name,
            total,
            Math.Max(0, available),
            usage,
            IsContainer: false,
            IsApproximate: true);

        return true;
    }

    private static long GetCurrentProcessUsageBytes()
    {
        try
        {
            using var process = Process.GetCurrentProcess();
            if (process.PrivateMemorySize64 > 0)
            {
                return process.PrivateMemorySize64;
            }

            if (process.WorkingSet64 > 0)
            {
                return process.WorkingSet64;
            }
        }
        catch
        {
            // 受限环境下可能无法读取进程信息，交给下面的兜底。
        }

        return Environment.WorkingSet;
    }
}
