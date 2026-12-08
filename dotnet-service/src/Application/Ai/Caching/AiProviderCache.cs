namespace Application.Ai.Caching;

/// <summary>
/// AI 模型配置的进程内快照缓存（单实例部署）。
/// <para>
/// 读取优先走缓存；候选为空时由调用方查库补上。整体替换引用，读侧无锁；
/// 并发重复加载无害（结果相同）。配置变更由 <c>AiProviderChangedNotification</c> 触发重载。
/// </para>
/// <para>
/// 注意：静态状态会跨单元测试泄漏，用例初始化时调用 <see cref="Clear"/>。
/// 多实例部署时 B 实例改了配置，A 实例不会自动感知（需靠“刷新缓存”）。
/// </para>
/// </summary>
public static class AiProviderCache
{
    private static volatile IReadOnlyList<AiProviderSnapshot> _items = [];
    private static long _stamp;

    /// <summary>全部配置（仅启用项；已按连接完整性过滤前的原始集合）</summary>
    public static IReadOnlyList<AiProviderSnapshot> All => _items;

    /// <summary>配置版本戳：每次替换递增，供运行态池判断是否需要重建</summary>
    public static long Stamp => Interlocked.Read(ref _stamp);

    /// <summary>原子替换</summary>
    public static void Replace(IEnumerable<AiProviderSnapshot> items)
    {
        _items = items.ToArray();
        Interlocked.Increment(ref _stamp);
    }

    /// <summary>清空（仅测试用）</summary>
    public static void Clear()
    {
        _items = [];
        Interlocked.Increment(ref _stamp);
    }
}
