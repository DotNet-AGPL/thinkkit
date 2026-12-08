using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.RateLimiting;
using Microsoft.AspNetCore.Routing;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;

namespace Shared.MemoryGuard;

/// <summary>内存守卫的统一注册入口。</summary>
public static class MemoryGuardExtensions
{
    /// <summary>限流策略名称。</summary>
    public const string PolicyName = "memory-guard";

    /// <summary>
    /// 注册内存守卫所需的服务、采样器、后台监控和限流策略。
    /// 必须在 <c>builder.Build()</c> 之前调用。
    /// </summary>
    public static IServiceCollection AddMemoryGuard(
        this IServiceCollection services,
        IConfiguration configuration)
    {
        var section = configuration.GetSection(MemoryGuardOptions.SectionName);

        services.AddOptions<MemoryGuardOptions>()
            .Bind(section)
            .Validate(
                options => options.HighWatermark > 0 && options.HighWatermark <= 1,
                "MemoryGuard:HighWatermark 必须在 (0, 1] 区间")
            .Validate(
                options => options.LowWatermark > 0 && options.LowWatermark < options.HighWatermark,
                "MemoryGuard:LowWatermark 必须大于 0 且小于 HighWatermark")
            .Validate(
                options => options.DegradedPermitLimit >= 1,
                "MemoryGuard:DegradedPermitLimit 必须大于等于 1")
            .Validate(
                options => options.SamplingIntervalSeconds is >= 1 and <= 60,
                "MemoryGuard:SamplingIntervalSeconds 必须在 1-60 之间")
            .ValidateOnStart();

        services.AddSingleton<IAvailableMemorySource>(CreateSource);
        services.AddSingleton<MemoryGuardLimiter>();
        services.AddSingleton<MemoryGuardMonitor>();
        services.AddHostedService(static provider => provider.GetRequiredService<MemoryGuardMonitor>());

        services.AddRateLimiter(options =>
            options.AddPolicy<string, MemoryGuardPolicy>(PolicyName));

        return services;
    }

    /// <summary>启用内存守卫。底层由 ASP.NET Core RateLimiting 中间件执行。</summary>
    public static TBuilder UseMemoryGuard<TBuilder>(this TBuilder app)
        where TBuilder : IApplicationBuilder
    {
        app.UseRateLimiter();
        return app;
    }

    /// <summary>
    /// 给路由分组挂载内存守卫策略。Enabled 在启动时读取，修改配置后需重启生效。
    /// </summary>
    public static TBuilder RequireMemoryGuard<TBuilder>(this TBuilder builder)
        where TBuilder : IEndpointRouteBuilder, IEndpointConventionBuilder
    {
        var enabled = builder.ServiceProvider
            .GetRequiredService<IOptions<MemoryGuardOptions>>()
            .Value.Enabled;

        if (enabled)
        {
            builder.RequireRateLimiting(PolicyName);
        }

        return builder;
    }

    private static IAvailableMemorySource CreateSource(IServiceProvider services)
    {
        IAvailableMemorySource primary;
        if (OperatingSystem.IsWindows())
        {
            primary = new WindowsAvailableMemorySource();
        }
        else
        {
            var cgroup = new CgroupMemorySource();
            primary = cgroup.IsSupported ? cgroup : new ManagedFallbackMemorySource();
        }

        if (primary is ManagedFallbackMemorySource)
        {
            return primary;
        }

        return new FallbackMemorySource(
            primary,
            new ManagedFallbackMemorySource(),
            services.GetRequiredService<ILogger<FallbackMemorySource>>());
    }
}
