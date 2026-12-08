using Microsoft.AspNetCore.Authorization;

namespace Shared.Authorization;

/// <summary>
/// 功能权限要求（标记型）。具体需要的权限码在端点元数据 <see cref="RequiredPermissionMetadata"/> 上，
/// 由 <see cref="PermissionAuthorizationHandler"/> 解析，从而支持「端点级覆盖组级」。
/// </summary>
public sealed class PermissionRequirement : IAuthorizationRequirement
{
    /// <summary>策略名（所有需要功能权限的端点共用）</summary>
    public const string PolicyName = "Permission";

    /// <summary>单例</summary>
    public static readonly PermissionRequirement Instance = new();

    private PermissionRequirement() { }
}
