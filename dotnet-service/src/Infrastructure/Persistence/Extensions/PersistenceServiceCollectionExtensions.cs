using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Infrastructure.Persistence.Identity;

namespace Infrastructure.Persistence.Extensions;

public static class PersistenceServiceCollectionExtensions
{
    /// <summary>
    /// 注册服务
    /// </summary>
    public static IServiceCollection AddDataServices(this IServiceCollection services, IConfiguration configuration)
    {
        services.AddIdentityConfig();

        services.AddMemoryCache();
        // 数据库上下文注册
        services.AddAppDbContext(configuration);

        return services;
    }
}

