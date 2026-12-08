using Application.Ai.Caching;
using Microsoft.Extensions.AI;

namespace Application.Ai.Services;

/// <summary>
/// 单个模型通道的运行态（进程内）：配置快照 + 并发信号量 + 冷却/失效标记。
/// <para>运行态不入库：每次请求都写库会带来无谓开销，重启后冷却丢失也无害（最多再被限流一次）。</para>
/// </summary>
public sealed class AiProviderRuntime
{
    internal AiProviderRuntime(AiProviderSnapshot config, int capacity, IChatClient client)
    {
        Config = config;
        Capacity = capacity;
        Gate = new SemaphoreSlim(capacity, capacity);
        Client = client;
        Fingerprint = FingerprintOf(config);
    }

    /// <summary>配置快照（配置重载时原地替换，信号量保持不变）</summary>
    public AiProviderSnapshot Config { get; internal set; }

    /// <summary>连接指纹：通道类型 / 端点 / 模型 / Key / 附加头任一变化都必须重建客户端</summary>
    public string Fingerprint { get; private set; }

    /// <summary>并发上限</summary>
    public int Capacity { get; }

    /// <summary>是否还有空位</summary>
    public bool HasSlot => Gate.CurrentCount > 0;

    /// <summary>当前在途请求数</summary>
    public int Inflight => Capacity - Gate.CurrentCount;

    /// <summary>冷却截止时间（429 后设置）</summary>
    public DateTime? CoolingUntil { get; internal set; }

    /// <summary>上次使用时间</summary>
    public DateTime? LastUsed { get; internal set; }

    /// <summary>上次失败原因（仅展示）</summary>
    public string? LastError { get; internal set; }

    /// <summary>凭据失效（401/403），本次进程内不再使用</summary>
    public bool Invalid { get; internal set; }

    internal SemaphoreSlim Gate { get; }

    internal IChatClient Client { get; private set; }

    /// <summary>
    /// 连接参数变更后就地重建客户端：复用信号量（不打断在途请求），并清掉旧 Key 的失效/冷却状态。
    /// </summary>
    internal void Rebuild(AiProviderSnapshot config, IChatClient client)
    {
        Config = config;
        Client = client;
        Fingerprint = FingerprintOf(config);
        Invalid = false;
        CoolingUntil = null;
        LastError = null;
    }

    /// <summary>连接指纹（只含影响 HTTP 调用的字段）</summary>
    internal static string FingerprintOf(AiProviderSnapshot config)
        => string.Join(
            '\u0001',
            config.SessionHeader ?? string.Empty,
            config.BaseUrl ?? string.Empty,
            config.Model ?? string.Empty,
            config.ApiKey ?? string.Empty,
            config.ExtraHeaders ?? string.Empty);
}
