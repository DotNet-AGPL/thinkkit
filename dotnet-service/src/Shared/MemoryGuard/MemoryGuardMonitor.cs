using Microsoft.Extensions.Hosting;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;

namespace Shared.MemoryGuard;

/// <summary>
/// 内存守卫监控器：周期采样、平滑、驱动状态机，并把状态写入限流闸门。
/// </summary>
public sealed class MemoryGuardMonitor : BackgroundService
{
    private const int SmoothingSamples = 3;
    private static readonly TimeSpan WarningInterval = TimeSpan.FromMinutes(1);

    private readonly MemoryGuardOptions _options;
    private readonly IAvailableMemorySource _source;
    private readonly MemoryGuardLimiter _limiter;
    private readonly ILogger<MemoryGuardMonitor> _logger;

    private readonly Queue<MemorySample> _window = new(SmoothingSamples);

    private int _mode;
    private DateTimeOffset? _belowThresholdSince;
    private long _lastReadWarningTicks;
    private MemorySample? _lastSample;

    public MemoryGuardMonitor(
        IOptions<MemoryGuardOptions> options,
        IAvailableMemorySource source,
        MemoryGuardLimiter limiter,
        ILogger<MemoryGuardMonitor> logger)
    {
        _options = options.Value;
        _source = source;
        _limiter = limiter;
        _logger = logger;
    }

    /// <summary>当前状态。</summary>
    public MemoryGuardMode Mode => (MemoryGuardMode)Volatile.Read(ref _mode);

    /// <summary>最近一次采样值，供诊断使用。</summary>
    public MemorySample? LastSample => _lastSample;

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        if (!_options.Enabled)
        {
            _logger.LogInformation("内存守卫已禁用");
            return;
        }

        var interval = TimeSpan.FromSeconds(Math.Clamp(_options.SamplingIntervalSeconds, 1, 60));
        using var timer = new PeriodicTimer(interval);

        if (_source.TryRead(out var startupSample) && startupSample.IsValid)
        {
            _lastSample = startupSample;
            LogStartup(startupSample);
        }
        else
        {
            WarnReadFailure();
        }

        Sample();

        try
        {
            while (await timer.WaitForNextTickAsync(stoppingToken))
            {
                Sample();
            }
        }
        catch (OperationCanceledException) when (stoppingToken.IsCancellationRequested)
        {
            // 正常停止。
        }
    }

    private void Sample()
    {
        if (!_source.TryRead(out var sample) || !sample.IsValid)
        {
            WarnReadFailure();
            return;
        }

        _lastSample = sample;

        _window.Enqueue(sample);
        while (_window.Count > SmoothingSamples)
        {
            _window.Dequeue();
        }

        var utilization = _window.Average(item => item.Utilization);
        var available = (long)Math.Round(_window.Average(item => (double)item.AvailableBytes));

        var decision = MemoryGuardStateMachine.Evaluate(
            _options,
            utilization,
            available,
            sample.TotalBytes,
            Mode,
            DateTimeOffset.UtcNow,
            _belowThresholdSince);

        _belowThresholdSince = decision.BelowThresholdSince;

        if (!decision.Changed)
        {
            return;
        }

        Volatile.Write(ref _mode, (int)decision.Mode);
        _limiter.SetMode(decision.Mode);

        if (decision.Mode == MemoryGuardMode.Degraded)
        {
            _logger.LogWarning(
                "内存守卫降级：利用率={Utilization:P1}，剩余可用={AvailableMiB:F1}MiB，占用={UsageMiB:F1}MiB，可支配={BudgetMiB:F1}MiB，来源={Source}，原因={Reason}，降级并发={PermitLimit}",
                utilization,
                available / 1024d / 1024d,
                sample.UsageBytes / 1024d / 1024d,
                sample.BudgetBytes / 1024d / 1024d,
                sample.Source,
                decision.Reason,
                _limiter.PermitLimit);
        }
        else
        {
            _logger.LogWarning(
                "内存守卫恢复：利用率={Utilization:P1}，剩余可用={AvailableMiB:F1}MiB，来源={Source}，并发限制已解除",
                utilization,
                available / 1024d / 1024d,
                sample.Source);
        }
    }

    private void LogStartup(MemorySample sample)
    {
        _logger.LogInformation(
            "内存守卫启动：来源={Source}，可支配={BudgetMiB:F1}MiB，总量={TotalMiB:F1}MiB，剩余可用={AvailableMiB:F1}MiB，占用={UsageMiB:F1}MiB，高水位={High:P0}，低水位={Low:P0}，降级并发={PermitLimit}，近似值={Approximate}",
            sample.Source,
            sample.BudgetBytes / 1024d / 1024d,
            sample.TotalBytes / 1024d / 1024d,
            sample.AvailableBytes / 1024d / 1024d,
            sample.UsageBytes / 1024d / 1024d,
            _options.HighWatermark,
            _options.LowWatermark,
            _limiter.PermitLimit,
            sample.IsApproximate);
    }

    private void WarnReadFailure()
    {
        var now = DateTimeOffset.UtcNow.UtcTicks;
        var last = Interlocked.Read(ref _lastReadWarningTicks);
        if (now - last < WarningInterval.Ticks)
        {
            return;
        }

        if (Interlocked.CompareExchange(ref _lastReadWarningTicks, now, last) != last)
        {
            return;
        }

        _logger.LogError("内存守卫无法读取内存指标，保持当前状态且不主动恢复");
    }
}
