using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.Extensions.Configuration;

namespace IntegrationTest;

/// <summary>
/// 集成测试宿主：用 Testing 环境启动真实应用（DI/EF/路由全部按生产方式装配），
/// 但数据库指向临时 SQLite 文件，且 Program 在 Testing 环境下跳过种子数据。
/// </summary>
public sealed class ApiHostFactory : WebApplicationFactory<Program>
{
    private readonly string _dbPath = Path.Combine(
        Path.GetTempPath(), $"thinkkit-it-{Guid.NewGuid():N}.db");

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
