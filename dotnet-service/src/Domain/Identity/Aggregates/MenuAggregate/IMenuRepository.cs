using Domain.Common;

namespace Domain.Identity.Aggregates.MenuAggregate;

/// <summary>菜单仓库接口</summary>
public interface IMenuRepository : IRepository<Menu>
{
    /// <summary>获取菜单树</summary>
    Task<List<Menu>> GetTreeAsync();

    /// <summary>获取完整菜单树</summary>
    Task<List<Menu>> GetTreeAllAsync();

    /// <summary>按父编码获取子菜单</summary>
    Task<List<Menu>> GetChildrenAsync(string? parentCode);

    /// <summary>按类型获取菜单</summary>
    Task<List<Menu>> GetByTypeAsync(string menuType);

    /// <summary>按编码获取菜单</summary>
    Task<Menu?> GetByCodeAsync(string code);

    /// <summary>获取所有启用菜单</summary>
    Task<List<Menu>> GetAllEnabledAsync();

    /// <summary>批量按编码获取菜单</summary>
    Task<List<Menu>> GetByCodesAsync(List<string> codes);

    /// <summary>获取所有菜单的权限标识（非空）</summary>
    Task<List<string>> GetAllPermissionsAsync();
}
