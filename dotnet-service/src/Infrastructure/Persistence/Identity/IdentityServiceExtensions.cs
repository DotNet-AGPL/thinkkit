using Microsoft.AspNetCore.Identity;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.DependencyInjection.Extensions;
using Domain.Identity.Aggregates.UserAggregate;
using Infrastructure.Persistence;

namespace Infrastructure.Persistence.Identity;

/// <summary>Identity 服务扩展</summary>
internal static class IdentityServiceExtensions
{
    internal static IServiceCollection AddIdentityConfig(this IServiceCollection services)
    {
        services.AddIdentityCore<User>(options =>
        {
            options.Password.RequiredLength = 6;
            options.Password.RequireDigit = false;
            options.Password.RequireNonAlphanumeric = false;
            options.Password.RequireUppercase = false;
            options.Password.RequireLowercase = false;
            options.Lockout.DefaultLockoutTimeSpan = TimeSpan.FromMinutes(15);
            options.Lockout.MaxFailedAccessAttempts = 5;
            options.Lockout.AllowedForNewUsers = true;
        })
        .AddEntityFrameworkStores<AppDbContext>()
        .AddDefaultTokenProviders();

        // UserManager 不经过仓储：替换默认 Store，让所有 Identity 用户查询都限定当前版本且未删除。
        services.RemoveAll<IUserStore<User>>();
        services.AddScoped<IUserStore<User>, AppUserStore>();

        // 所有密码使用 Argon2id。
        services.RemoveAll<IPasswordHasher<User>>();
        services.AddScoped<IPasswordHasher<User>, Argon2idPasswordHasher>();

        return services;
    }
}
