using Infrastructure.Options;

namespace Presentation.Config;

/// <summary>强类型配置绑定（各 Options 节集中注册）</summary>
public static class OptionsConfig
{
    public static IServiceCollection AddOptionsConfig(this IServiceCollection services, IConfiguration configuration)
    {
        services.Configure<JwtOptions>(configuration.GetSection(JwtOptions.SectionName));
        services.Configure<StorageOptions>(configuration.GetSection(StorageOptions.SectionName));
        services.Configure<AppOptions>(configuration.GetSection(AppOptions.SectionName));
        services.Configure<DatabaseOptions>(configuration.GetSection(DatabaseOptions.SectionName));

        services.AddOptions<Argon2idPasswordHasherOptions>()
            .Bind(configuration.GetSection(Argon2idPasswordHasherOptions.SectionName))
            .Validate(o => o.Parallelism >= 1, "Parallelism 必须大于等于 1")
            .Validate(o => o.TimeCost >= 1, "TimeCost 必须大于等于 1")
            .Validate(
                o => (long)o.MemoryCostKib >= 8L * o.Parallelism,
                "MemoryCostKib 必须大于等于 8 * Parallelism（Argon2 规范下限，MemoryCostKib 单位 KiB，Parallelism 单位 lane）")
            .ValidateOnStart();

        return services;
    }
}
