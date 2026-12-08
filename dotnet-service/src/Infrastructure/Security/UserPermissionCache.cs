using Shared.Authorization;
using Domain.Identity.Aggregates.RoleAggregate;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Logging;

namespace Infrastructure.Security;

/// <summary>
/// 用户功能权限缓存：<c>userCode → 权限码集合</c>。
/// 60 秒过期，避免每次请求都打库；权限变更最迟 60 秒生效（无主动失效）。
/// 读取失败按「无权限」处理（fail-closed）。
/// </summary>
public sealed class UserPermissionCache : IUserPermissionProvider
{
    private static readonly TimeSpan Ttl = TimeSpan.FromSeconds(60);
    private static readonly IReadOnlySet<string> Empty = new HashSet<string>(StringComparer.Ordinal);

    private readonly IMemoryCache _cache;
    private readonly IServiceScopeFactory _scopeFactory;
    private readonly ILogger<UserPermissionCache> _logger;


    /// <summary>构造函数</summary>
    public UserPermissionCache(
        IMemoryCache cache,
        IServiceScopeFactory scopeFactory,
        ILogger<UserPermissionCache> logger)
    {
        _cache = cache;
        _scopeFactory = scopeFactory;
        _logger = logger;
    }

    /// <summary>获取用户权限码集合</summary>
    public async Task<IReadOnlySet<string>> GetAsync(string userCode, CancellationToken cancellationToken)
    {
        var key = CacheKey(userCode);

        if (_cache.TryGetValue(key, out string[]? cached) && cached is not null)
            return new HashSet<string>(cached, StringComparer.Ordinal);

        string[] permissions;
        try
        {
            using var scope = _scopeFactory.CreateScope();
            var grantService = scope.ServiceProvider.GetRequiredService<UserMenuGrantDomainService>();
            var list = await grantService.GetUserPermissionsAsync(userCode);
            permissions = list
                .Where(p => !string.IsNullOrWhiteSpace(p))
                .Distinct(StringComparer.Ordinal)
                .ToArray();
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "加载用户功能权限失败，按无权限处理 userCode={UserCode}", userCode);
            return Empty;
        }

        _cache.Set(key, permissions, Ttl);
        return new HashSet<string>(permissions, StringComparer.Ordinal);
    }

    private static string CacheKey(string userCode) => $"perm:user:{userCode}";
}
