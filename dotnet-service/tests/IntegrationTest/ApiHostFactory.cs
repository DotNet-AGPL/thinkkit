using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.Extensions.Configuration;

namespace IntegrationTest;

/// <summary>
/// 集成测试宿主基类：用 Testing 环境启动真实应用（DI/EF/路由全部按生产方式装配），
/// 但数据库指向临时 SQLite 文件，且 Program 在 Testing 环境下跳过种子数据。
/// </summary>
public abstract class TestHostFactoryBase : WebApplicationFactory<Program>
{
    private readonly string _dbPath = Path.Combine(
        Path.GetTempPath(), $"thinkkit-it-{Guid.NewGuid():N}.db");

    /// <summary>额外配置覆盖（子类按需提供）</summary>
    protected virtual IReadOnlyDictionary<string, string?> Overrides { get; }
        = new Dictionary<string, string?>();

    protected override void ConfigureWebHost(IWebHostBuilder builder)
    {
        builder.UseEnvironment("Testing");

        // 不占用真实端口（默认 appsettings 的 0.0.0.0:80 在测试里没必要且可能冲突）
        builder.UseSetting("urls", "http://127.0.0.1:0");

        builder.ConfigureAppConfiguration((_, config) =>
        {
            config.AddInMemoryCollection(new Dictionary<string, string?>
            {
                ["ConnectionStrings:SQLite"] = $"Data Source={_dbPath}",
                ["Ai:Enabled"] = "false",
            });

            if (Overrides.Count > 0)
                config.AddInMemoryCollection(Overrides);
        });
    }

    protected override void Dispose(bool disposing)
    {
        base.Dispose(disposing);

        foreach (var suffix in new[] { string.Empty, "-wal", "-shm" })
        {
            try { File.Delete(_dbPath + suffix); } catch { /* 清理失败不影响测试结果 */ }
        }
    }
}

/// <summary>默认宿主（无部署前缀），作为所有集成测试的共享 fixture</summary>
public sealed class ApiHostFactory : TestHostFactoryBase
{
}

/// <summary>多级部署前缀宿主（App:PathBase=/a/b），用于验证前缀场景</summary>
public sealed class PathBaseHostFactory : TestHostFactoryBase
{
    protected override IReadOnlyDictionary<string, string?> Overrides { get; }
        = new Dictionary<string, string?>
        {
            ["App:PathBase"] = "/a/b",
        };
}
