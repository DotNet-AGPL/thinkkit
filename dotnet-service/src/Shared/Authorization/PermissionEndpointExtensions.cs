using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
namespace Shared.Authorization;

/// <summary>端点权限声明扩展</summary>
public static class PermissionEndpointExtensions
{
    /// <summary>
    /// 声明端点/路由组所需功能权限码（满足任意一个即可）。
    /// 挂在组上作用于全组；挂在单个端点上可覆盖组级规则。
    /// </summary>
    public static TBuilder RequirePermission<TBuilder>(this TBuilder builder, params string[] codes)
        where TBuilder : IEndpointConventionBuilder
    {
        if (codes.Length == 0)
            throw new ArgumentException("至少需要一个权限码", nameof(codes));

        builder.WithMetadata(new RequiredPermissionMetadata(codes));
        builder.RequireAuthorization(PermissionRequirement.PolicyName);
        return builder;
    }

    /// <summary>
    /// 声明端点仅需登录、不校验功能权限。
    /// 用于跨页面共享的只读数据（下拉选项、选择器树）与本人接口。
    /// </summary>
    public static TBuilder AllowAnyAuthenticated<TBuilder>(this TBuilder builder)
        where TBuilder : IEndpointConventionBuilder
    {
        builder.WithMetadata(AllowAnyAuthenticatedMetadata.Instance);
        builder.RequireAuthorization();
        return builder;
    }

    /// <summary>
    /// 声明「访问本人数据即可，访问他人数据需要指定权限」。
    /// 用于 <c>/user/{userCode}/menus</c> 这类既服务当前用户、又被管理页复用的端点。
    /// </summary>
    public static TBuilder RequireSelfOrPermission<TBuilder>(
        this TBuilder builder,
        string routeValueName,
        string permissionCode)
        where TBuilder : IEndpointConventionBuilder
    {
        builder.WithMetadata(new SelfOrPermissionMetadata(routeValueName, permissionCode));
        builder.RequireAuthorization(PermissionRequirement.PolicyName);
        return builder;
    }

    /// <summary>声明仅超级管理员（isAdmin=true）可访问</summary>
    public static TBuilder RequireAdminOnly<TBuilder>(this TBuilder builder)
        where TBuilder : IEndpointConventionBuilder
    {
        builder.WithMetadata(AdminOnlyMetadata.Instance);
        builder.RequireAuthorization(PermissionRequirement.PolicyName);
        return builder;
    }
}
