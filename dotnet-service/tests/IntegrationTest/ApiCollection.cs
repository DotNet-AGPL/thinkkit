using Xunit;

namespace IntegrationTest;

/// <summary>
/// 所有集成测试共用一个宿主（单个 WebApplicationFactory）：
/// 1) 避免每个测试类各自启动一次真实 Host（慢一倍）
/// 2) 串行执行，规避端口/临时库/进程检查的竞争
/// </summary>
[CollectionDefinition(Name)]
public sealed class ApiCollection : ICollectionFixture<ApiHostFactory>
{
    public const string Name = "api-host";
}
