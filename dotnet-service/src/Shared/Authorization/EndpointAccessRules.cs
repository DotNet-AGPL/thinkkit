using Microsoft.AspNetCore.Http;

namespace Shared.Authorization;

/// <summary>端点访问规则标记（用于「端点级覆盖组级」的解析）</summary>
public interface IEndpointAccessRule
{
}

/// <summary>
/// 端点所需功能权限码。挂在路由组上作用于全组，挂在单个端点上可覆盖组级规则。
/// </summary>
/// <param name="codes">满足任意一个即可（AnyOf）</param>
public sealed class RequiredPermissionMetadata(params string[] codes) : IEndpointAccessRule
{
    /// <summary>权限码集合（任意命中即放行）</summary>
    public IReadOnlyList<string> Codes { get; } = codes;

    /// <summary>用于日志/审计展示</summary>
    public override string ToString() => string.Join("|", Codes);
}

/// <summary>
/// 「本人可访问，或具备指定权限」规则。用于 <c>/user/{userCode}/...</c> 这类
/// 既服务于当前用户、又被管理页复用的端点，避免普通用户取不到自己的菜单/权限。
/// </summary>
/// <param name="routeValueName">路由参数名（如 userCode）</param>
/// <param name="permissionCode">访问他人数据时所需的权限码</param>
public sealed class SelfOrPermissionMetadata(string routeValueName, string permissionCode) : IEndpointAccessRule
{
    /// <summary>路由参数名</summary>
    public string RouteValueName { get; } = routeValueName;

    /// <summary>访问他人数据时所需的权限码</summary>
    public string PermissionCode { get; } = permissionCode;

    /// <summary>用于日志/审计展示</summary>
    public override string ToString() => $"self:{RouteValueName}|{PermissionCode}";
}

/// <summary>
/// 仅超级管理员可访问（isAdmin=true）。用于通用文件列表/删除等运维接口。
/// </summary>
public sealed class AdminOnlyMetadata : IEndpointAccessRule
{
    /// <summary>单例</summary>
    public static readonly AdminOnlyMetadata Instance = new();

    private AdminOnlyMetadata() { }
}

/// <summary>
/// 显式声明「仅需登录、不校验功能权限」。用于跨页面共享的只读数据（下拉选项、选择器树、本人接口等）。
/// </summary>
public sealed class AllowAnyAuthenticatedMetadata : IEndpointAccessRule
{
    /// <summary>单例</summary>
    public static readonly AllowAnyAuthenticatedMetadata Instance = new();

    private AllowAnyAuthenticatedMetadata() { }
}
