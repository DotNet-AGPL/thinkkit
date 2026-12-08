using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Logging.Abstractions;
using Microsoft.Extensions.Options;
using Shared.MemoryGuard;

namespace UnitTest;

public class MemoryGuardTests
{
    private const long Mib = 1024L * 1024;
    private const long Gib = 1024L * Mib;

    private static readonly MemoryGuardOptions DefaultOptions = new()
    {
        HighWatermark = 0.75,
        LowWatermark = 0.60,
        DegradedPermitLimit = 8
    };

    [Fact]
    public void Options_DefaultWatermarks_AreExpected()
    {
        var options = new MemoryGuardOptions();

        Assert.Equal(0.75, options.HighWatermark);
        Assert.Equal(0.60, options.LowWatermark);
        Assert.True(options.HighWatermark > options.LowWatermark);
    }

    [Fact]
    public void ComputeMinimumAvailableBytes_ClampsBetween128And512MiB()
    {
        Assert.Equal(128 * Mib, MemoryGuardStateMachine.ComputeMinimumAvailableBytes(1 * Gib));
        Assert.Equal(128 * Mib, MemoryGuardStateMachine.ComputeMinimumAvailableBytes(2 * Gib));

        var expected16GiB = (long)Math.Ceiling(16 * Gib * 0.02);
        Assert.Equal(expected16GiB, MemoryGuardStateMachine.ComputeMinimumAvailableBytes(16 * Gib));

        Assert.Equal(512 * Mib, MemoryGuardStateMachine.ComputeMinimumAvailableBytes(64 * Gib));
        Assert.Equal(128 * Mib, MemoryGuardStateMachine.ComputeMinimumAvailableBytes(0));
    }

    [Fact]
    public void Evaluate_NormalStaysNormal_WhenBothSignalsHealthy()
    {
        var decision = MemoryGuardStateMachine.Evaluate(
            DefaultOptions,
            utilization: 0.10,
            availableBytes: 8 * Gib,
            totalBytes: 16 * Gib,
            MemoryGuardMode.Normal,
            DateTimeOffset.UnixEpoch,
            belowThresholdSince: null);

        Assert.Equal(MemoryGuardMode.Normal, decision.Mode);
        Assert.False(decision.Changed);
    }

    [Fact]
    public void Evaluate_NormalDegrades_OnUtilization()
    {
        var decision = MemoryGuardStateMachine.Evaluate(
            DefaultOptions,
            utilization: 0.80,
            availableBytes: 8 * Gib,
            totalBytes: 16 * Gib,
            MemoryGuardMode.Normal,
            DateTimeOffset.UnixEpoch,
            belowThresholdSince: null);

        Assert.Equal(MemoryGuardMode.Degraded, decision.Mode);
        Assert.True(decision.Changed);
        Assert.Equal("utilization-high", decision.Reason);
    }

    [Fact]
    public void Evaluate_NormalDegrades_OnLowAvailableMemory()
    {
        var decision = MemoryGuardStateMachine.Evaluate(
            DefaultOptions,
            utilization: 0.10,
            availableBytes: 100 * Mib,
            totalBytes: 16 * Gib,
            MemoryGuardMode.Normal,
            DateTimeOffset.UnixEpoch,
            belowThresholdSince: null);

        Assert.Equal(MemoryGuardMode.Degraded, decision.Mode);
        Assert.True(decision.Changed);
        Assert.Equal("available-low", decision.Reason);
    }

    [Fact]
    public void Evaluate_DegradedDoesNotRecover_AboveLowWatermark()
    {
        var now = DateTimeOffset.UnixEpoch.AddMinutes(5);
        var decision = MemoryGuardStateMachine.Evaluate(
            DefaultOptions,
            utilization: 0.65,
            availableBytes: 8 * Gib,
            totalBytes: 16 * Gib,
            MemoryGuardMode.Degraded,
            now,
            belowThresholdSince: now.AddMinutes(-10));

        Assert.Equal(MemoryGuardMode.Degraded, decision.Mode);
        Assert.False(decision.Changed);
        Assert.Null(decision.BelowThresholdSince);
    }

    [Fact]
    public void Evaluate_DegradedHoldsRecovery_ForTenSeconds()
    {
        var now = DateTimeOffset.UnixEpoch.AddMinutes(5);

        var first = MemoryGuardStateMachine.Evaluate(
            DefaultOptions,
            utilization: 0.40,
            availableBytes: 8 * Gib,
            totalBytes: 16 * Gib,
            MemoryGuardMode.Degraded,
            now,
            belowThresholdSince: null);

        Assert.Equal(MemoryGuardMode.Degraded, first.Mode);
        Assert.Equal("recovery-holding", first.Reason);
        Assert.Equal(now, first.BelowThresholdSince);

        var beforeHold = MemoryGuardStateMachine.Evaluate(
            DefaultOptions,
            utilization: 0.40,
            availableBytes: 8 * Gib,
            totalBytes: 16 * Gib,
            MemoryGuardMode.Degraded,
            now.AddSeconds(9.9),
            belowThresholdSince: first.BelowThresholdSince);

        Assert.Equal(MemoryGuardMode.Degraded, beforeHold.Mode);

        var afterHold = MemoryGuardStateMachine.Evaluate(
            DefaultOptions,
            utilization: 0.40,
            availableBytes: 8 * Gib,
            totalBytes: 16 * Gib,
            MemoryGuardMode.Degraded,
            now.AddSeconds(10),
            belowThresholdSince: first.BelowThresholdSince);

        Assert.Equal(MemoryGuardMode.Normal, afterHold.Mode);
        Assert.True(afterHold.Changed);
    }

    [Fact]
    public void Evaluate_DegradedResetsHold_WhenRecoveryNeedsMoreHeadroom()
    {
        var now = DateTimeOffset.UnixEpoch.AddMinutes(5);
        var minimumAvailable = MemoryGuardStateMachine.ComputeMinimumAvailableBytes(16 * Gib);

        var decision = MemoryGuardStateMachine.Evaluate(
            DefaultOptions,
            utilization: 0.40,
            availableBytes: (long)(minimumAvailable * 1.2),
            totalBytes: 16 * Gib,
            MemoryGuardMode.Degraded,
            now,
            belowThresholdSince: now.AddMinutes(-10));

        Assert.Equal(MemoryGuardMode.Degraded, decision.Mode);
        Assert.False(decision.Changed);
        Assert.Null(decision.BelowThresholdSince);
    }

    [Fact]
    public void Sample_ContainerBudget_IsCgroupLimit()
    {
        var sample = new MemorySample(
            "test",
            TotalBytes: 1 * Gib,
            AvailableBytes: 400 * Mib,
            UsageBytes: 600 * Mib,
            IsContainer: true,
            IsApproximate: false);

        Assert.Equal(1 * Gib, sample.BudgetBytes);
        Assert.Equal(600d / 1024, sample.Utilization, 6);
    }

    [Fact]
    public void Sample_SharedBudget_AddsAvailableAndUsage()
    {
        var sample = new MemorySample(
            "test",
            TotalBytes: 16 * Gib,
            AvailableBytes: 4 * Gib,
            UsageBytes: 1 * Gib,
            IsContainer: false,
            IsApproximate: false);

        Assert.Equal(5 * Gib, sample.BudgetBytes);
        Assert.Equal(0.2, sample.Utilization, 6);
    }

    [Fact]
    public void Limiter_NormalMode_NeverRejectsAndDoesNotCount()
    {
        var limiter = new MemoryGuardLimiter(Options.Create(new MemoryGuardOptions
        {
            DegradedPermitLimit = 2
        }));

        var leases = new List<System.Threading.RateLimiting.RateLimitLease>();
        for (var i = 0; i < 50; i++)
        {
            var lease = limiter.AttemptAcquire(1);
            Assert.True(lease.IsAcquired);
            leases.Add(lease);
        }

        Assert.Equal(0, limiter.InFlight);
        Assert.Equal(0, limiter.TotalRejected);

        foreach (var lease in leases)
        {
            lease.Dispose();
        }
    }

    [Fact]
    public void Limiter_DegradedMode_RejectsBeyondPermitLimit_AndReleasesPermits()
    {
        var limiter = new MemoryGuardLimiter(Options.Create(new MemoryGuardOptions
        {
            DegradedPermitLimit = 2
        }));
        limiter.SetMode(MemoryGuardMode.Degraded);

        var first = limiter.AttemptAcquire(1);
        var second = limiter.AttemptAcquire(1);
        Assert.True(first.IsAcquired);
        Assert.True(second.IsAcquired);
        Assert.Equal(2, limiter.InFlight);

        var rejected = limiter.AttemptAcquire(1);
        Assert.False(rejected.IsAcquired);
        Assert.Equal(1, limiter.TotalRejected);

        first.Dispose();
        Assert.Equal(1, limiter.InFlight);

        var third = limiter.AttemptAcquire(1);
        Assert.True(third.IsAcquired);
        Assert.Equal(2, limiter.InFlight);

        second.Dispose();
        third.Dispose();
        Assert.Equal(0, limiter.InFlight);
    }

    [Fact]
    public void Limiter_DegradedMode_ReleasesPermitOnlyOnce()
    {
        var limiter = new MemoryGuardLimiter(Options.Create(new MemoryGuardOptions
        {
            DegradedPermitLimit = 1
        }));
        limiter.SetMode(MemoryGuardMode.Degraded);

        var lease = limiter.AttemptAcquire(1);
        Assert.True(lease.IsAcquired);
        Assert.Equal(1, limiter.InFlight);

        lease.Dispose();
        lease.Dispose();

        Assert.Equal(0, limiter.InFlight);
    }

    [Fact]
    public void Limiter_DegradedMode_DoesNotOverIssueUnderContention()
    {
        const int permits = 4;
        var limiter = new MemoryGuardLimiter(Options.Create(new MemoryGuardOptions
        {
            DegradedPermitLimit = permits
        }));
        limiter.SetMode(MemoryGuardMode.Degraded);

        var current = 0;
        var peak = 0;
        var acquired = 0;

        Parallel.For(0, 400, _ =>
        {
            using var lease = limiter.AttemptAcquire(1);
            if (!lease.IsAcquired)
            {
                return;
            }

            Interlocked.Increment(ref acquired);
            var running = Interlocked.Increment(ref current);

            var observed = Volatile.Read(ref peak);
            while (observed < running)
            {
                var original = Interlocked.CompareExchange(ref peak, running, observed);
                if (original == observed)
                {
                    break;
                }

                observed = Volatile.Read(ref peak);
            }

            Thread.SpinWait(5000);
            Interlocked.Decrement(ref current);
        });

        Assert.True(acquired > 0);
        Assert.InRange(peak, 1, permits);
        Assert.Equal(0, limiter.InFlight);
    }

    [Fact]
    public void FallbackSource_UsesFallback_WhenPrimaryFails()
    {
        var fallbackSample = new MemorySample("fallback", 2 * Gib, 1 * Gib, 512 * Mib, false, true);
        var source = new FallbackMemorySource(
            new FakeSource("primary", success: false, fallbackSample),
            new FakeSource("fallback", success: true, fallbackSample),
            NullLogger<FallbackMemorySource>.Instance);

        Assert.True(source.TryRead(out var sample));
        Assert.Equal("fallback", sample.Source);
        Assert.True(sample.IsApproximate);
    }

    [Fact]
    public void FallbackSource_ReturnsFalse_WhenBothFail()
    {
        var empty = default(MemorySample);
        var source = new FallbackMemorySource(
            new FakeSource("primary", success: false, empty),
            new FakeSource("fallback", success: false, empty),
            NullLogger<FallbackMemorySource>.Instance);

        Assert.False(source.TryRead(out _));
    }

    [Fact]
    public void AddMemoryGuard_BindsConfiguration()
    {
        var configuration = BuildConfiguration(new Dictionary<string, string?>
        {
            ["MemoryGuard:Enabled"] = "true",
            ["MemoryGuard:HighWatermark"] = "0.75",
            ["MemoryGuard:LowWatermark"] = "0.55",
            ["MemoryGuard:DegradedPermitLimit"] = "4",
            ["MemoryGuard:SamplingIntervalSeconds"] = "2"
        });

        using var provider = BuildServices(configuration);
        var options = provider.GetRequiredService<IOptions<MemoryGuardOptions>>().Value;

        Assert.True(options.Enabled);
        Assert.Equal(0.75, options.HighWatermark);
        Assert.Equal(0.55, options.LowWatermark);
        Assert.Equal(4, options.DegradedPermitLimit);
        Assert.Equal(2, options.SamplingIntervalSeconds);
    }

    [Fact]
    public void AddMemoryGuard_RejectsLowWatermarkAboveHighWatermark()
    {
        var configuration = BuildConfiguration(new Dictionary<string, string?>
        {
            ["MemoryGuard:HighWatermark"] = "0.50",
            ["MemoryGuard:LowWatermark"] = "0.60"
        });

        using var provider = BuildServices(configuration);

        var exception = Assert.Throws<OptionsValidationException>(
            () => _ = provider.GetRequiredService<IOptions<MemoryGuardOptions>>().Value);

        Assert.Contains("LowWatermark", exception.Message, StringComparison.Ordinal);
    }

    [Fact]
    public void AddMemoryGuard_RejectsNonPositivePermitLimit()
    {
        var configuration = BuildConfiguration(new Dictionary<string, string?>
        {
            ["MemoryGuard:DegradedPermitLimit"] = "0"
        });

        using var provider = BuildServices(configuration);

        var exception = Assert.Throws<OptionsValidationException>(
            () => _ = provider.GetRequiredService<IOptions<MemoryGuardOptions>>().Value);

        Assert.Contains("DegradedPermitLimit", exception.Message, StringComparison.Ordinal);
    }

    [Fact]
    public void AddMemoryGuard_UsesDefaultsWhenSectionMissing()
    {
        var configuration = BuildConfiguration(new Dictionary<string, string?>());

        using var provider = BuildServices(configuration);
        var options = provider.GetRequiredService<IOptions<MemoryGuardOptions>>().Value;

        Assert.True(options.Enabled);
        Assert.Equal(0.75, options.HighWatermark);
        Assert.Equal(0.60, options.LowWatermark);
        Assert.Equal(8, options.DegradedPermitLimit);
        Assert.Equal(1, options.SamplingIntervalSeconds);
    }

    [Fact]
    public void AddMemoryGuard_TreatsEmptyValueAsDefault()
    {
        var configuration = BuildConfiguration(new Dictionary<string, string?>
        {
            ["MemoryGuard:HighWatermark"] = string.Empty,
            ["MemoryGuard:DegradedPermitLimit"] = string.Empty
        });

        using var provider = BuildServices(configuration);
        var options = provider.GetRequiredService<IOptions<MemoryGuardOptions>>().Value;

        Assert.Equal(0.75, options.HighWatermark);
        Assert.Equal(8, options.DegradedPermitLimit);
    }

    [Fact]
    public void AddMemoryGuard_RejectsNonNumericHighWatermark()
    {
        var configuration = BuildConfiguration(new Dictionary<string, string?>
        {
            ["MemoryGuard:HighWatermark"] = "abc"
        });

        using var provider = BuildServices(configuration);

        var exception = Assert.Throws<InvalidOperationException>(
            () => _ = provider.GetRequiredService<IOptions<MemoryGuardOptions>>().Value);

        Assert.Contains("HighWatermark", exception.Message, StringComparison.Ordinal);
    }

    private static IConfiguration BuildConfiguration(Dictionary<string, string?> values)
        => new ConfigurationBuilder().AddInMemoryCollection(values).Build();

    private static ServiceProvider BuildServices(IConfiguration configuration)
    {
        var services = new ServiceCollection();
        services.AddLogging();
        services.AddMemoryGuard(configuration);
        return services.BuildServiceProvider();
    }

    private sealed class FakeSource(string name, bool success, MemorySample sample) : IAvailableMemorySource
    {
        public string Name => name;

        public bool TryRead(out MemorySample value)
        {
            value = success ? sample : default;
            return success;
        }
    }
}
