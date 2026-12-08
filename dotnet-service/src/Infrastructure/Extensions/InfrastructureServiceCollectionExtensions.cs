using Infrastructure.Security;
using Microsoft.Extensions.DependencyInjection;

namespace Infrastructure.Extensions;

public static class InfrastructureServiceCollectionExtensions
{
    /// <summary>
    /// 注册服务
    /// </summary>
    public static IServiceCollection AddInfrastructureServices(this IServiceCollection services)
    {
        // AutoWire服务注册
        services.AddInfrastructureAutoWireServices();

        // 用户功能权限缓存（Domain 解析 + 60s 缓存）；接口映射到同一实例，保证 InvalidateAll 生效
        services.AddMemoryCache();
        services.AddSingleton<UserPermissionCache>();
        services.AddSingleton<Shared.Authorization.IUserPermissionProvider>(
            sp => sp.GetRequiredService<UserPermissionCache>());

        return services;
    }
}
