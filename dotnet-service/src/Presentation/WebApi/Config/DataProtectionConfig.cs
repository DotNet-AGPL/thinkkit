using Microsoft.AspNetCore.DataProtection;

namespace Presentation.Config;

/// <summary>数据保护配置：固定密钥目录（随发布携带的 Properties/DataProtectionKeys），禁用自动生成/滚动</summary>
public static class DataProtectionConfig
{
    /// <summary>应用隔离名称（固定，避免部署路径变化导致旧密钥失效）</summary>
    private const string ApplicationName = "ThinkKit";

    /// <summary>默认密钥寿命（约 100 年，保证固定 key 长期不过期）</summary>
    private static readonly TimeSpan KeyLifetime = TimeSpan.FromDays(36500);

    public static IServiceCollection AddDataProtectionConfig(this IServiceCollection services)
    {
        var dir = Path.Combine(AppContext.BaseDirectory, "Properties", "DataProtectionKeys");
        Directory.CreateDirectory(dir);

        services.AddDataProtection()
            .SetApplicationName(ApplicationName)
            .SetDefaultKeyLifetime(KeyLifetime)
            .PersistKeysToFileSystem(new DirectoryInfo(dir))
            .DisableAutomaticKeyGeneration();

        return services;
    }
}
