using Domain.Common;

namespace Domain.Identity.Aggregates.RoleAggregate;

/// <summary>角色仓库接口</summary>
public interface IRoleRepository : IRepository<Role>
{
    /// <summary>按编码获取角色</summary>
    Task<Role?> GetByCodeAsync(string code);

    /// <summary>按编码列表批量获取角色</summary>
    Task<List<Role>> GetByCodesAsync(List<string> codes);

    /// <summary>获取所有启用角色</summary>
    Task<List<Role>> GetEnabledRolesAsync();

    /// <summary>获取角色成员列表</summary>
    Task<List<RoleMember>> GetMembersAsync(string roleCode);

    /// <summary>按类型获取角色成员列表</summary>
    Task<List<RoleMember>> GetMembersByTypeAsync(string roleCode, RoleMember.MemberTypeEnum memberType);

    /// <summary>获取角色菜单列表</summary>
    Task<List<RoleMenu>> GetMenusAsync(string roleCode);

    /// <summary>获取角色菜单编码列表</summary>
    Task<List<string>> GetMenuCodesAsync(string roleCode);

    /// <summary>按成员编码获取角色编码列表</summary>
    Task<List<string>> GetRoleCodesByMemberCodeAsync(string memberCode, RoleMember.MemberTypeEnum memberType);

    /// <summary>按多个成员编码获取角色编码列表</summary>
    Task<List<string>> GetRoleCodesByMemberCodesAsync(List<string> memberCodes, RoleMember.MemberTypeEnum memberType);

    /// <summary>添加角色成员</summary>
    void AddMember(RoleMember entity);

    /// <summary>按类型删除角色成员</summary>
    Task DeleteMemberAsync(string roleCode, string memberCode, RoleMember.MemberTypeEnum memberType);

    /// <summary>添加角色菜单</summary>
    void AddMenu(RoleMenu entity);

    /// <summary>按菜单编码删除角色菜单</summary>
    Task DeleteMenuAsync(string roleCode, string menuCode);

    /// <summary>删除角色所有菜单</summary>
    Task DeleteAllMenusAsync(string roleCode);
}
