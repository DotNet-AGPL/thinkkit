using System.Collections.Concurrent;
using Application.Ai.Caching;
using Application.Ai.Options;
using Domain.Ai.Aggregates.AiProviderAggregate;
using Domain.Common;
using Microsoft.AspNetCore.Http;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;

namespace Application.Ai.Services;

/// <summary>
/// 模型通道池：按通道的并发上限调度，池满则排队等待（不设全局并发上限）。
/// <para>
/// 选路：会话粘性优先（保缓存命中）→ 有空位的通道里按命中权重加权随机。
/// 失败：429 冷却、401/403 进程内失效，随后换下一个通道。
/// </para>
/// </summary>
[Singleton]
public sealed class AiProviderPool
{
    /// <summary>排队轮询间隔</summary>
    private const int PollMilliseconds = 100;

    /// <summary>粘性表上限（超过则整体清空，避免无限增长）</summary>
    private const int StickyLimit = 500;

    private readonly IAiChatClientFactory _factory;
    private readonly IServiceScopeFactory _scopeFactory;
    private readonly AiOptions _options;
    private readonly ILogger<AiProviderPool> _logger;

    private readonly object _sync = new();
    private readonly Dictionary<string, AiProviderRuntime> _runtimes = new(StringComparer.Ordinal);
    private readonly ConcurrentDictionary<string, string> _sticky = new(StringComparer.Ordinal);
    private readonly SemaphoreSlim _initGate = new(1, 1);
    private long _stamp = -1;

    /// <summary>构造函数</summary>
    public AiProviderPool(
        IAiChatClientFactory factory,
        IServiceScopeFactory scopeFactory,
        IOptions<AiOptions> options,
        ILogger<AiProviderPool> logger)
    {
        _factory = factory;
        _scopeFactory = scopeFactory;
        _options = options.Value;
        _logger = logger;
    }

    /// <summary>是否存在可用的通道配置（缓存为空时先查库补上）</summary>
    public async Task<bool> HasAvailableAsync(CancellationToken cancellationToken)
    {
        await EnsureLoadedAsync(cancellationToken);
        Sync();
        return AiProviderCache.All.Any(x => x.Enabled && x.IsReady);
    }

    /// <summary>
    /// 取一个通道槽位：池满时一直等待（只受 <paramref name="cancellationToken"/> 取消约束）。
    /// </summary>
    public async Task<AiProviderLease> AcquireAsync(string? sessionKey, CancellationToken cancellationToken)
    {
        await EnsureLoadedAsync(cancellationToken);

        if (!AiProviderCache.All.Any(x => x.Enabled && x.IsReady))
            throw new BusinessException(StatusCodes.Status503ServiceUnavailable, "AI 未配置模型通道");

        while (true)
        {
            Sync();

            var runtime = Pick(sessionKey);
            if (runtime is not null && runtime.Gate.Wait(0))
            {
                runtime.LastUsed = DateTime.Now;
                return new AiProviderLease(runtime, sessionKey);
            }

            // 池满要等；但「全部通道都已失效」不该让用户干等到超时
            if (AllUnusable())
                throw new BusinessException(
                    StatusCodes.Status503ServiceUnavailable,
                    "AI 通道凭据全部失效，请到“AI 模型配置”更新 Key 或新增通道");

            AiCallContext.Current?.NotifyQueued();
            await Task.Delay(PollMilliseconds, cancellationToken);
        }
    }

    /// <summary>是否已无任何可用通道（全部被标记凭据失效）</summary>
    private bool AllUnusable()
    {
        lock (_sync)
            return _runtimes.Count > 0 && _runtimes.Values.All(x => x.Invalid);
    }

    /// <summary>调用成功：记录会话粘性</summary>
    public void ReportSuccess(AiProviderLease lease)
    {
        var runtime = lease.Runtime;
        runtime.LastError = null;

        if (string.IsNullOrEmpty(lease.SessionKey))
            return;

        if (_sticky.Count >= StickyLimit)
            _sticky.Clear();

        _sticky[lease.SessionKey] = runtime.Config.Code;
    }

    /// <summary>调用失败：按类型标记冷却/失效</summary>
    public void ReportFailure(AiProviderLease lease, AiProviderFailure failure, string? message)
    {
        var runtime = lease.Runtime;
        runtime.LastError = Truncate(message, 200);

        switch (failure)
        {
            case AiProviderFailure.Misconfigured:
                // 配置写错（模型名/请求头）通常要靠管理员修正，先冷却一段时间避免每条请求都白跑一次
                runtime.CoolingUntil = DateTime.Now.AddSeconds(CooldownSeconds(runtime.Config));
                break;

            case AiProviderFailure.Quota:
                runtime.CoolingUntil = DateTime.Now.AddSeconds(CooldownSeconds(runtime.Config));
                break;

            case AiProviderFailure.Unauthorized:
                runtime.Invalid = true;
                break;
        }

        _logger.LogWarning(
            "AI 通道调用失败 code={Code} kind={Kind} message={Message}",
            runtime.Config.Code,
            failure,
            Truncate(message, 200));
    }

    /// <summary>运行态快照（管理页展示在途/冷却）</summary>
    public IReadOnlyList<AiProviderRuntime> Snapshot()
    {
        Sync();
        lock (_sync)
            return _runtimes.Values.ToList();
    }

    /// <summary>释放会话粘性（通道停用/删除时调用）</summary>
    public void ForgetSticky(string providerCode)
    {
        foreach (var pair in _sticky)
        {
            if (string.Equals(pair.Value, providerCode, StringComparison.Ordinal))
                _sticky.TryRemove(pair.Key, out _);
        }
    }

    // ==================== 选路 ====================

    private AiProviderRuntime? Pick(string? sessionKey)
    {
        List<AiProviderRuntime> all;
        lock (_sync)
            all = _runtimes.Values.Where(x => x.Config.Enabled && x.Config.IsReady && !x.Invalid).ToList();

        if (all.Count == 0)
            return null;

        var now = DateTime.Now;
        var ready = all.Where(x => x.CoolingUntil is null || x.CoolingUntil <= now).ToList();

        // 全部在冷却：忽略冷却继续尝试，避免永久排队（额度恢复前失败由上层记日志）
        var candidates = ready.Count > 0 ? ready : all;

        if (!string.IsNullOrEmpty(sessionKey)
            && _sticky.TryGetValue(sessionKey, out var stickyCode))
        {
            var sticky = candidates.FirstOrDefault(x => string.Equals(x.Config.Code, stickyCode, StringComparison.Ordinal));
            if (sticky is not null && sticky.HasSlot)
                return sticky;
        }

        var withSlot = candidates.Where(x => x.HasSlot).ToArray();
        return withSlot.Length == 0 ? null : Weighted(withSlot);
    }

    private static AiProviderRuntime Weighted(AiProviderRuntime[] items)
    {
        var total = items.Sum(x => Math.Clamp(x.Config.HitRate, AiConstants.MinHitRate, AiConstants.MaxHitRate));
        var roll = Random.Shared.Next(1, total + 1);

        foreach (var item in items)
        {
            roll -= Math.Clamp(item.Config.HitRate, AiConstants.MinHitRate, AiConstants.MaxHitRate);
            if (roll <= 0)
                return item;
        }

        return items[^1];
    }

    // ==================== 配置同步 ====================

    /// <summary>缓存为空时查库补上（并发首访只补一次）</summary>
    private async Task EnsureLoadedAsync(CancellationToken cancellationToken)
    {
        if (AiProviderCache.All.Count > 0)
            return;

        await _initGate.WaitAsync(cancellationToken);
        try
        {
            if (AiProviderCache.All.Count > 0)
                return;

            using var scope = _scopeFactory.CreateScope();
            var repository = scope.ServiceProvider.GetRequiredService<IAiProviderRepository>();
            await AiProviderLoader.LoadAsync(repository, cancellationToken);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "加载 AI 模型配置失败");
        }
        finally
        {
            _initGate.Release();
        }
    }

    /// <summary>配置版本变化时重建运行态（容量不变的通道复用信号量，避免打断在途请求）</summary>
    private void Sync()
    {
        var stamp = AiProviderCache.Stamp;
        if (stamp == _stamp)
            return;

        lock (_sync)
        {
            if (stamp == _stamp)
                return;

            var next = new Dictionary<string, AiProviderRuntime>(StringComparer.Ordinal);

            foreach (var config in AiProviderCache.All.Where(x => x.Enabled && x.IsReady))
            {
                var capacity = Math.Clamp(
                    config.MaxConcurrency,
                    AiConstants.MinConcurrency,
                    AiConstants.MaxConcurrency);

                var fingerprint = AiProviderRuntime.FingerprintOf(config);

                if (_runtimes.TryGetValue(config.Code, out var existing) && existing.Capacity == capacity)
                {
                    if (existing.Fingerprint == fingerprint)
                    {
                        // 只是权重/冷却/输出预算变了：保留客户端，不打断在途请求
                        existing.Config = config;
                        next[config.Code] = existing;
                        continue;
                    }

                    // 改了 Key / 端点 / 模型 / 类型：复用信号量，重建客户端（否则新 Key 要等到重启才生效）
                    try
                    {
                        existing.Rebuild(config, _factory.Create(config));
                        next[config.Code] = existing;
                    }
                    catch (Exception ex)
                    {
                        _logger.LogError(ex, "重建 AI 通道客户端失败 code={Code}", config.Code);
                    }

                    continue;
                }

                try
                {
                    next[config.Code] = new AiProviderRuntime(config, capacity, _factory.Create(config));
                }
                catch (Exception ex)
                {
                    _logger.LogError(ex, "创建 AI 通道客户端失败 code={Code}", config.Code);
                }
            }

            _runtimes.Clear();
            foreach (var pair in next)
                _runtimes[pair.Key] = pair.Value;

            _stamp = stamp;
        }
    }

    private static string? Truncate(string? value, int max)
        => string.IsNullOrEmpty(value) || value.Length <= max ? value : value[..max];

    /// <summary>冷却秒数（通道可覆盖全局默认，限制在 1-3600）</summary>
    private int CooldownSeconds(AiProviderSnapshot config)
        => Math.Clamp(config.CooldownSeconds ?? _options.CooldownSeconds, 1, 3600);
}
