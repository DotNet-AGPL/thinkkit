using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Http;

namespace Shared.Authorization;

/// <summary>
/// 功能权限判定：
/// 1) 端点未声明规则 → 放行（仅登录，缺口由启动期审计拦截）；
/// 2) 端点声明 AllowAnyAuthenticated → 放行；
/// 3) 超管（isAdmin=true）→ 放行；
/// 4) SelfOrPermission：访问本人数据放行，否则校验权限码；
/// 5) RequiredPermission：权限码集合命中任意一个 → 放行。
/// 端点级规则优先于组级规则（取最后一条 <see cref="IEndpointAccessRule"/>）。
/// </summary>
public sealed class PermissionAuthorizationHandler : AuthorizationHandler<PermissionRequirement>
{
    private readonly IHttpContextAccessor _httpContextAccessor;
    private readonly IUserPermissionProvider _permissionProvider;

    /// <summary>构造函数</summary>
    public PermissionAuthorizationHandler(
        IHttpContextAccessor httpContextAccessor,
        IUserPermissionProvider permissionProvider)
    {
        _httpContextAccessor = httpContextAccessor;
        _permissionProvider = permissionProvider;
    }

    /// <inheritdoc />
    protected override async Task HandleRequirementAsync(
        AuthorizationHandlerContext context,
        PermissionRequirement requirement)
    {
        var httpContext = _httpContextAccessor.HttpContext;
        var rule = httpContext?.GetEndpoint()?.Metadata.GetOrderedMetadata<IEndpointAccessRule>().LastOrDefault();

        if (rule is null || rule is AllowAnyAuthenticatedMetadata)
        {
            context.Succeed(requirement);
            return;
        }

        if (context.User.HasClaim("isAdmin", "true"))
        {
            context.Succeed(requirement);
            return;
        }

        if (rule is AdminOnlyMetadata)
            return;

        var userCode = context.User.FindFirst("userCode")?.Value;
        if (string.IsNullOrEmpty(userCode))
            return;

        switch (rule)
        {
            case SelfOrPermissionMetadata self:
                var routeValue = httpContext?.Request.RouteValues[self.RouteValueName]?.ToString();
                if (string.Equals(routeValue, userCode, StringComparison.Ordinal))
                {
                    context.Succeed(requirement);
                    return;
                }

                var selfGranted = await _permissionProvider.GetAsync(userCode, CancellationToken.None);
                if (selfGranted.Contains(self.PermissionCode))
                    context.Succeed(requirement);
                break;

            case RequiredPermissionMetadata required:
                var granted = await _permissionProvider.GetAsync(userCode, CancellationToken.None);
                if (required.Codes.Any(granted.Contains))
                    context.Succeed(requirement);
                break;
        }
    }
}
