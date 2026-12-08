using Domain.Common;
using Domain.Identity.Aggregates.MenuAggregate;
using Domain.Identity.Aggregates.UserAggregate;

namespace Domain.Identity.Aggregates.RoleAggregate;

/// <summary>
/// 用户菜单授权领域服务：把「用户 → 角色（直接 / 部门继承 / 岗位继承）→ 角色菜单 → 菜单闭包 → 权限码」
/// 这条规则收拢在领域层，应用层只负责编排与 DTO。
/// </summary>
[Scoped]
public class UserMenuGrantDomainService
{
    private readonly IRoleRepository _roleRepository;
    private readonly IMenuRepository _menuRepository;
    private readonly IUserRepository _userRepository;

    public UserMenuGrantDomainService(
        IRoleRepository roleRepository,
        IMenuRepository menuRepository,
        IUserRepository userRepository)
    {
        _roleRepository = roleRepository;
        _menuRepository = menuRepository;
        _userRepository = userRepository;
    }

    /// <summary>解析用户全部角色编码：直接角色 ∪ 部门继承 ∪ 岗位继承</summary>
    public async Task<List<string>> GetUserRoleCodesAsync(string userCode)
    {
        // 1. 直接角色
        var directRoleCodes = await _roleRepository.GetRoleCodesByMemberCodeAsync(userCode, RoleMember.MemberTypeEnum.USER);

        // 2. 部门继承角色
        var userDepts = await _userRepository.GetUserDepartmentsByCodeAsync(userCode);
        var deptCodes = userDepts.Select(d => d.DeptCode).Distinct().ToList();
        var deptRoleCodes = await _roleRepository.GetRoleCodesByMemberCodesAsync(deptCodes, RoleMember.MemberTypeEnum.DEPARTMENT);

        // 3. 岗位继承角色
        var postCodes = userDepts
            .Where(d => !string.IsNullOrEmpty(d.PostCode))
            .Select(d => d.PostCode!)
            .Distinct()
            .ToList();
        var postRoleCodes = await _roleRepository.GetRoleCodesByMemberCodesAsync(postCodes, RoleMember.MemberTypeEnum.POST);

        // 合并去重
        return directRoleCodes
            .Union(deptRoleCodes)
            .Union(postRoleCodes)
            .Distinct()
            .ToList();
    }

    /// <summary>判断是否超级管理员</summary>
    public async Task<bool> IsSuperAdminAsync(string userCode)
    {
        var user = await _userRepository.GetByCodeAsync(userCode);
        return user != null && user.IsAdmin;
    }

    /// <summary>获取用户可访问的菜单（超管=全部启用；普通用户=角色菜单闭包）</summary>
    public async Task<List<Menu>> GetUserMenusAsync(string userCode)
    {
        if (await IsSuperAdminAsync(userCode))
            return await _menuRepository.GetAllEnabledAsync();

        var roleCodes = await GetUserRoleCodesAsync(userCode);
        if (roleCodes.Count == 0)
            return new List<Menu>();

        var grantedMenuCodes = new List<string>();
        foreach (var roleCode in roleCodes)
            grantedMenuCodes.AddRange(await _roleRepository.GetMenuCodesAsync(roleCode));

        grantedMenuCodes = grantedMenuCodes.Distinct().ToList();
        if (grantedMenuCodes.Count == 0)
            return new List<Menu>();

        var enabledMenus = await _menuRepository.GetAllEnabledAsync();
        return Menu.ResolveClosure(enabledMenus, grantedMenuCodes);
    }

    /// <summary>获取用户权限码（与菜单闭包保持一致）</summary>
    public async Task<List<string>> GetUserPermissionsAsync(string userCode)
    {
        if (await IsSuperAdminAsync(userCode))
            return await _menuRepository.GetAllPermissionsAsync();

        var menus = await GetUserMenusAsync(userCode);
        return menus
            .Where(menu => !string.IsNullOrEmpty(menu.Permission))
            .Select(menu => menu.Permission!)
            .Distinct(StringComparer.Ordinal)
            .ToList();
    }

    /// <summary>判断用户是否拥有指定权限（超管恒为 true）</summary>
    public async Task<bool> CheckPermissionAsync(string userCode, string permission)
    {
        if (await IsSuperAdminAsync(userCode))
            return true;

        var permissions = await GetUserPermissionsAsync(userCode);
        return permissions.Contains(permission);
    }

    /// <summary>解析用户首页菜单：按角色顺序取第一个「启用角色 + 有效首页菜单」</summary>
    public async Task<Menu?> GetUserHomeMenuAsync(string userCode)
    {
        var roleCodes = await GetUserRoleCodesAsync(userCode);
        if (roleCodes.Count == 0)
            return null;

        foreach (var roleCode in roleCodes)
        {
            var role = await _roleRepository.GetByCodeAsync(roleCode);
            if (role == null || !role.Status || string.IsNullOrWhiteSpace(role.HomeMenuCode))
                continue;

            var menu = await _menuRepository.GetByCodeAsync(role.HomeMenuCode);
            if (menu != null && menu.Status && !menu.Deleted)
                return menu;
        }

        return null;
    }
}
