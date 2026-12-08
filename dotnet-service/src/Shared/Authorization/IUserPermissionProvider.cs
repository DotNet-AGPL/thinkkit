namespace Shared.Authorization;

/// <summary>
/// 当前用户功能权限码来源。实现方负责缓存与数据读取；读取失败应返回空集合（fail-closed）。
/// </summary>
public interface IUserPermissionProvider
{
    /// <summary>获取指定用户的功能权限码集合</summary>
    Task<IReadOnlySet<string>> GetAsync(string userCode, CancellationToken cancellationToken);
}
