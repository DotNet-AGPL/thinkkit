namespace Shared.MemoryGuard;

/// <summary>
/// 内存守卫配置。启动时读取一次，修改后需重启生效。
/// </summary>
public sealed class MemoryGuardOptions
{
    public const string SectionName = "MemoryGuard";

    /// <summary>是否启用内存守卫。关闭时不挂载限流策略。</summary>
    public bool Enabled { get; set; } = true;

    /// <summary>进入降级状态的利用率阈值（0-1），默认与 .NET GC 的 HighMemoryPercent 默认值对齐。</summary>
    public double HighWatermark { get; set; } = 0.75;

    /// <summary>退出降级状态的利用率阈值（0-1），必须小于 HighWatermark；默认与 0.75 形成 15 个百分点的迟滞带。</summary>
    public double LowWatermark { get; set; } = 0.60;

    /// <summary>降级状态下允许的并发请求数。</summary>
    public int DegradedPermitLimit { get; set; } = 8;

    /// <summary>内存采样周期（秒）。</summary>
    public int SamplingIntervalSeconds { get; set; } = 1;
}
