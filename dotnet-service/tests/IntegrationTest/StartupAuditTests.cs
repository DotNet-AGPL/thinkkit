using Application.Ai.Services;
using Microsoft.AspNetCore.Routing;
using Microsoft.Extensions.DependencyInjection;
using Shared.Authorization;

namespace IntegrationTest;

/// <summary>
/// 启动期审计（原先在 Program 启动时同步执行，现下沉到这里由测试把关）：
/// 1) 所有 /api 端点必须显式声明访问规则（fail-closed）
/// 2) AI 工具面必须只读且固定两个工具
/// </summary>
[Collection(ApiCollection.Name)]
public sealed class StartupAuditTests
{
    private readonly ApiHostFactory _factory;

    public StartupAuditTests(ApiHostFactory factory) => _factory = factory;

    [Fact]
    public void 所有Api端点必须声明访问规则()
    {
        var dataSources = _factory.Services.GetServices<EndpointDataSource>().ToList();

        Assert.NotEmpty(dataSources);

        var audited = EndpointAuthorizationAudit.Verify(dataSources);

        // 端点数量随业务增长，这里只做下界保护，核心断言是 Verify 内部"缺规则即抛异常"
        Assert.True(audited >= 100, $"审计到的 /api 端点仅 {audited} 个，疑似路由未完整注册");
    }

    [Fact]
    public void Ai工具面必须只读且固定两个工具()
    {
        using var scope = _factory.Services.CreateScope();
        var registry = scope.ServiceProvider.GetRequiredService<AiToolRegistry>();

        // Verify 内部断言：恰好 search_tools / query_data 两个只读工具
        AiToolRegistry.Verify(registry.BuildTools());

        Assert.True(registry.Queries.Count >= 1, $"AI 只读聚合仅 {registry.Queries.Count} 个，疑似聚合注册缺失");
    }
}
