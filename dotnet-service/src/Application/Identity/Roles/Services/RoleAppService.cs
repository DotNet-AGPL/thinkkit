using Application.Identity.Roles.Dto;
using Application.Identity.Roles.Vo;
using Domain.Common;
using Domain.Identity.Aggregates.DepartmentAggregate;
using Domain.Identity.Aggregates.MenuAggregate;
using Domain.Identity.Aggregates.RoleAggregate;
using Domain.Identity.Aggregates.UserAggregate;

using Microsoft.AspNetCore.Http;
namespace Application.Identity.Roles.Services;

/// <summary>角色服务</summary>
[Scoped]
public class RoleAppService
{
    private readonly IRoleRepository _roleRepository;
    private readonly IMenuRepository _menuRepository;
    private readonly IUserRepository _userRepository;
    private readonly IDepartmentRepository _departmentRepository;
    private readonly RoleDomainService _roleDomainService;
    private readonly UserMenuGrantDomainService _userMenuGrant;
    private readonly IUnitOfWork _unitOfWork;

    public RoleAppService(
        IRoleRepository roleRepository,
        IMenuRepository menuRepository,
        IUserRepository userRepository,
        IDepartmentRepository departmentRepository,
        RoleDomainService roleDomainService,
        UserMenuGrantDomainService userMenuGrant,
        IUnitOfWork unitOfWork)
    {
        _roleRepository = roleRepository;
        _menuRepository = menuRepository;
        _userRepository = userRepository;
        _departmentRepository = departmentRepository;
        _roleDomainService = roleDomainService;
        _userMenuGrant = userMenuGrant;
        _unitOfWork = unitOfWork;
    }

    /// <summary>获取所有启用角色</summary>
    public async Task<List<RoleManageVo.DetailVo>> GetEnabledRolesAsync()
    {
        var roles = await _roleRepository.GetEnabledRolesAsync();
        var result = new List<RoleManageVo.DetailVo>();
        foreach (var role in roles)
            result.Add(await ToRoleVoAsync(role));
        return result;
    }

    /// <summary>创建角色</summary>
    public async Task<RoleManageVo.DetailVo> CreateAsync(RoleManageDto.CreateDto dto)
    {
        var role = dto.ToEntity();

        _roleRepository.Add(role);
        await _unitOfWork.CommitAsync();
        return await ToRoleVoAsync(role);
    }

    /// <summary>更新角色</summary>
    public async Task UpdateAsync(string code, RoleManageDto.UpdateDto dto)
    {
        var role = await _roleRepository.GetByCodeAsync(code);
        if (role == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "角色不存在");

        var next = role.Copy();
        dto.ApplyTo(next);

        _roleRepository.Update(role, next);
        await _unitOfWork.CommitAsync();
    }

    private async Task<RoleManageVo.DetailVo> ToRoleVoAsync(Role role)
    {
        var menuCodes = await _roleRepository.GetMenuCodesAsync(role.Code);
        var homeMenuName = (string?)null;
        if (!string.IsNullOrEmpty(role.HomeMenuCode))
        {
            var homeMenu = await _menuRepository.GetByCodeAsync(role.HomeMenuCode);
            homeMenuName = homeMenu?.Name;
        }
        var userCount = (await _roleRepository.GetMembersByTypeAsync(role.Code, RoleMember.MemberTypeEnum.USER)).Count;
        var departmentCount = (await _roleRepository.GetMembersByTypeAsync(role.Code, RoleMember.MemberTypeEnum.DEPARTMENT)).Count;

        var vo = RoleManageVo.DetailVo.From(role);
        vo.HomeMenuName = homeMenuName;
        vo.MenuCodes = menuCodes;
        vo.UserCount = userCount;
        vo.DepartmentCount = departmentCount;
        return vo;
    }

    /// <summary>删除角色</summary>
    public async Task DeleteAsync(string code)
    {
        var role = await _roleRepository.GetByCodeAsync(code);
        if (role == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "角色不存在");

        _roleRepository.Delete(role);
        await _unitOfWork.CommitAsync();
    }

    // ==================== 角色成员管理 ====================

    /// <summary>获取角色用户成员</summary>
    public async Task<List<RoleManageVo.UserVo>> GetUserMembersAsync(string roleCode)
    {
        var members = await _roleRepository.GetMembersByTypeAsync(roleCode, RoleMember.MemberTypeEnum.USER);
        if (members.Count == 0)
            return new List<RoleManageVo.UserVo>();

        var users = await _userRepository.GetByCodesAsync(members.Select(m => m.MemberCode).Distinct().ToList());
        var userByCode = users.ToDictionary(u => u.Code);

        return members.Select(m =>
        {
            userByCode.TryGetValue(m.MemberCode, out var u);
            return new RoleManageVo.UserVo
            {
                Id = m.Id,
                Code = m.Code,
                Name = u?.Nickname ?? u?.UserName,
                UserCode = m.MemberCode,
                Username = u?.UserName,
                Nickname = u?.Nickname,
                CreateTime = m.CreateTime
            };
        }).ToList();
    }

    /// <summary>获取角色部门成员</summary>
    public async Task<List<RoleManageVo.DepartmentVo>> GetDepartmentMembersAsync(string roleCode)
    {
        var members = await _roleRepository.GetMembersByTypeAsync(roleCode, RoleMember.MemberTypeEnum.DEPARTMENT);
        if (members.Count == 0)
            return new List<RoleManageVo.DepartmentVo>();

        var depts = await _departmentRepository.GetByCodesAsync(members.Select(m => m.MemberCode).Distinct().ToList());
        var deptByCode = depts.ToDictionary(d => d.Code);

        return members.Select(m =>
        {
            deptByCode.TryGetValue(m.MemberCode, out var d);
            return new RoleManageVo.DepartmentVo
            {
                Id = m.Id,
                Code = m.Code,
                Name = d?.Name,
                DeptCode = m.MemberCode,
                DepartmentName = d?.Name,
                DepartmentCode = d?.Code,
                ParentCode = d?.ParentCode,
                LeaderName = d?.LeaderName,
                CreateTime = m.CreateTime
            };
        }).ToList();
    }

    /// <summary>获取角色岗位成员</summary>
    public async Task<List<RoleManageVo.PostVo>> GetPostMembersAsync(string roleCode)
    {
        var members = await _roleRepository.GetMembersByTypeAsync(roleCode, RoleMember.MemberTypeEnum.POST);
        if (members.Count == 0)
            return new List<RoleManageVo.PostVo>();

        var posts = await _departmentRepository.GetPostsByCodesAsync(members.Select(m => m.MemberCode).Distinct().ToList());
        var postByCode = posts.ToDictionary(p => p.Code);

        return members.Select(m =>
        {
            postByCode.TryGetValue(m.MemberCode, out var p);
            return new RoleManageVo.PostVo
            {
                Id = m.Id,
                Code = m.Code,
                PostCode = m.MemberCode,
                PostName = p?.Name,
                PostCategory = p?.Category,
                PostLevel = p?.Level.ToString(),
                PostLevelName = p == null ? null : PostLevelName(p.Level),
                DeptCode = p?.DeptCode,
                CreateTime = m.CreateTime
            };
        }).ToList();
    }

    private static string PostLevelName(Post.LevelEnum level) => level switch
    {
        Post.LevelEnum.JUNIOR => "初级",
        Post.LevelEnum.MIDDLE => "中级",
        Post.LevelEnum.SENIOR => "高级",
        Post.LevelEnum.EXPERT => "资深",
        Post.LevelEnum.MASTER => "专家",
        _ => level.ToString()
    };

    /// <summary>添加角色成员</summary>
    public async Task AddMemberAsync(string roleCode, string memberCode, RoleMember.MemberTypeEnum memberType)
    {
        var member = new RoleMember
        {
            RoleCode = roleCode,
            MemberCode = memberCode,
            MemberType = memberType
        };
        _roleRepository.AddMember(member);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>删除角色成员</summary>
    public async Task RemoveMemberAsync(string roleCode, string memberCode, RoleMember.MemberTypeEnum memberType)
    {
        await _roleRepository.DeleteMemberAsync(roleCode, memberCode, memberType);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>同步角色成员</summary>
    public async Task SyncRoleMembersAsync(string roleCode, List<string> addMemberCodes, List<string> removeMemberCodes, RoleMember.MemberTypeEnum memberType)
    {
        if (removeMemberCodes.Count > 0)
        {
            foreach (var memberCode in removeMemberCodes)
            {
                await _roleRepository.DeleteMemberAsync(roleCode, memberCode, memberType);
            }
        }

        if (addMemberCodes.Count > 0)
        {
            foreach (var memberCode in addMemberCodes)
            {
                var member = new RoleMember
                {
                    RoleCode = roleCode,
                    MemberCode = memberCode,
                    MemberType = memberType
                };
                _roleRepository.AddMember(member);
            }
        }

        await _unitOfWork.CommitAsync();
    }

    // ==================== 角色菜单管理 ====================

    /// <summary>获取角色菜单</summary>
    public async Task<List<RoleManageVo.MenuVo>> GetMenusAsync(string roleCode)
    {
        var roleMenus = await _roleRepository.GetMenusAsync(roleCode);
        if (roleMenus.Count == 0)
            return new List<RoleManageVo.MenuVo>();

        var menus = await _menuRepository.GetByCodesAsync(roleMenus.Select(m => m.MenuCode).Distinct().ToList());
        var menuByCode = menus.ToDictionary(m => m.Code);

        return roleMenus.Select(rm =>
        {
            menuByCode.TryGetValue(rm.MenuCode, out var m);
            return new RoleManageVo.MenuVo
            {
                Id = rm.Id,
                RoleCode = rm.RoleCode,
                MenuCode = rm.MenuCode,
                MenuName = m?.Name,
                MenuType = m?.MenuType.ToString(),
                Path = m?.Path,
                Icon = m?.Icon,
                Permission = m?.Permission,
                ParentCode = m?.ParentCode,
                Ancestors = m?.Ancestors,
                CreateTime = rm.CreateTime
            };
        }).ToList();
    }

    /// <summary>分配菜单</summary>
    public async Task AssignMenusAsync(string roleCode, List<string> menuCodes)
    {
        await _roleRepository.DeleteAllMenusAsync(roleCode);

        foreach (var menuCode in menuCodes)
        {
            _roleRepository.AddMenu(new RoleMenu
            {
                RoleCode = roleCode,
                MenuCode = menuCode
            });
        }

        await _unitOfWork.CommitAsync();
    }

    /// <summary>删除角色单个菜单</summary>
    public async Task RemoveMenuAsync(string roleCode, string menuCode)
    {
        await _roleRepository.DeleteMenuAsync(roleCode, menuCode);
        await _unitOfWork.CommitAsync();
    }

    // ==================== 角色首页菜单 ====================

    /// <summary>设置角色首页菜单</summary>
    public async Task SetRoleHomeMenuAsync(string roleCode, string? menuCode)
    {
        var role = await _roleRepository.GetByCodeAsync(roleCode);
        if (role == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "角色不存在");

        if (menuCode != null)
            await _roleDomainService.EnsureHomeMenuEligibleAsync(menuCode);

        var next = role.Copy();
        next.HomeMenuCode = menuCode;
        _roleRepository.Update(role, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>获取角色首页菜单编码</summary>
    public async Task<string?> GetRoleHomeMenuCodeAsync(string roleCode)
    {
        var role = await _roleRepository.GetByCodeAsync(roleCode);
        return role?.HomeMenuCode;
    }

    // ==================== 用户维度查询 ====================

    /// <summary>获取用户首页菜单</summary>
    public Task<Menu?> GetUserHomeMenuAsync(string userCode) => _userMenuGrant.GetUserHomeMenuAsync(userCode);
}