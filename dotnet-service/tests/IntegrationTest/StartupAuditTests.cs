using Application.Ai.Services;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.AspNetCore.Routing;
using Microsoft.Extensions.DependencyInjection;
using Shared.Authorization;
using System.Net;

namespace IntegrationTest;

/// <summary>
/// 启动期审计（原先在 Program 启动时同步执行，现下沉到这里由测试把关）：
/// 1) 所有 /api 端点必须显式声明访问规则（fail-closed）
/// 2) AI 工具面必须只读且固定两个工具
/// 3) 根路径 / 与多级部署前缀都应直达前端入口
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

    [Fact]
    public async Task 根路径应重定向到前端入口()
    {
        var client = _factory.CreateClient(new WebApplicationFactoryClientOptions
        {
            AllowAutoRedirect = false,
        });

        var response = await client.GetAsync("/");

        Assert.Equal(HttpStatusCode.Redirect, response.StatusCode);
        Assert.Equal("/static/", response.Headers.Location?.ToString());
    }

    [Fact]
    public async Task 多级前缀下应重定向到前端入口()
    {
        using var factory = new PathBaseHostFactory();
        var client = factory.CreateClient(new WebApplicationFactoryClientOptions
        {
            AllowAutoRedirect = false,
        });

        // 带斜杠 /a/b/ 与不带斜杠 /a/b 都应跳转
        foreach (var path in new[] { "/a/b", "/a/b/" })
        {
            var response = await client.GetAsync(path);
            Assert.Equal(HttpStatusCode.Redirect, response.StatusCode);
            Assert.Equal("/a/b/static/", response.Headers.Location?.ToString());
        }
    }
}
