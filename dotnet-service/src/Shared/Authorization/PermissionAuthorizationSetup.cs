using Microsoft.AspNetCore.Authorization;
using Microsoft.Extensions.DependencyInjection;

namespace Shared.Authorization;

/// <summary>功能授权服务注册（授权原语与注册入口同处一层，宿主只需调用扩展方法）</summary>
public static class PermissionAuthorizationSetup
{
    /// <summary>注册授权处理器</summary>
    public static IServiceCollection AddPermissionAuthorization(this IServiceCollection services)
    {
        services.AddHttpContextAccessor();
        services.AddScoped<IAuthorizationHandler, PermissionAuthorizationHandler>();
        return services;
    }

    /// <summary>注册功能权限策略</summary>
    public static AuthorizationOptions AddPermissionPolicy(this AuthorizationOptions options)
    {
        options.AddPolicy(
            PermissionRequirement.PolicyName,
            policy => policy
                .RequireAuthenticatedUser()
                .AddRequirements(PermissionRequirement.Instance));
        return options;
    }
}
