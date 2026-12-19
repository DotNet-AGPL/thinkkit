using Application.Ai.Services;
using Microsoft.Extensions.DependencyInjection;

namespace IntegrationTest;

/// <summary>
/// 取消启动期预热后，AI 通道配置依赖 AiProviderPool 的懒加载（缓存为空时查库补一次）。
/// 这条测试确保该路径在真实 DI 下可用，且"没有配置通道"时安全返回 false。
/// </summary>
[Collection(ApiCollection.Name)]
public sealed class AiProviderLazyLoadTests
{
    private readonly ApiHostFactory _factory;

    public AiProviderLazyLoadTests(ApiHostFactory factory) => _factory = factory;

    [Fact]
    public async Task 通道缓存懒加载_空库时返回不可用且不抛异常()
    {
        var pool = _factory.Services.GetRequiredService<AiProviderPool>();

        var available = await pool.HasAvailableAsync(CancellationToken.None);

        Assert.False(available);
    }
}
