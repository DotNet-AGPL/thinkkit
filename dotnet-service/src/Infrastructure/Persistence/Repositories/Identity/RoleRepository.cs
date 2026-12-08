using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Identity.Aggregates.RoleAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.Identity;

/// <summary>角色仓库实现</summary>
[Scoped(typeof(IRoleRepository))]
public class RoleRepository : RepositoryBase<Role>, IRoleRepository
{
    public RoleRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    private DbSet<RoleMember> Members => _dbContext.Set<RoleMember>();
    private DbSet<RoleMenu> Menus => _dbContext.Set<RoleMenu>();

    /// <summary>删除角色时级联：软删除其成员与菜单（子表）</summary>
    protected override void CascadeDeleteChildren(Role role)
    {
        foreach (var member in Members.Current().Where(m => m.RoleCode == role.Code).ToList())
            DeleteVersioned(member);
        foreach (var menu in Menus.Current().Where(m => m.RoleCode == role.Code).ToList())
            DeleteVersioned(menu);
    }

    public Task<Role?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);

    public async Task<List<Role>> GetByCodesAsync(List<string> codes)
    {
        if (codes == null || codes.Count == 0)
            return new List<Role>();
        return await Entities.Current().Where(r => codes.Contains(r.Code) && !r.Deleted).ToListAsync();
    }

    public async Task<List<Role>> GetEnabledRolesAsync()
    {
        return await Entities.Current().Where(r => r.Status && !r.Deleted)
            .OrderBy(r => r.Sort)
            .ToListAsync();
    }

    public async Task<List<RoleMember>> GetMembersAsync(string roleCode)
    {
        return await Members.Current()
            .Where(m => m.RoleCode == roleCode && !m.Deleted)
            .ToListAsync();
    }

    public async Task<List<RoleMember>> GetMembersByTypeAsync(string roleCode, RoleMember.MemberTypeEnum memberType)
    {
        return await Members.Current()
            .Where(m => m.RoleCode == roleCode && m.MemberType == memberType && !m.Deleted)
            .ToListAsync();
    }

    public async Task<List<RoleMenu>> GetMenusAsync(string roleCode)
    {
        return await Menus.Current()
            .Where(m => m.RoleCode == roleCode && !m.Deleted)
            .ToListAsync();
    }

    public async Task<List<string>> GetMenuCodesAsync(string roleCode)
    {
        return await Menus.Current()
            .Where(m => m.RoleCode == roleCode && !m.Deleted)
            .Select(m => m.MenuCode)
            .ToListAsync();
    }

    public async Task<List<string>> GetRoleCodesByMemberCodeAsync(string memberCode, RoleMember.MemberTypeEnum memberType)
    {
        return await Members.Current()
            .Where(m => m.MemberCode == memberCode && m.MemberType == memberType && !m.Deleted)
            .Select(m => m.RoleCode)
            .Distinct()
            .ToListAsync();
    }

    public async Task<List<string>> GetRoleCodesByMemberCodesAsync(List<string> memberCodes, RoleMember.MemberTypeEnum memberType)
    {
        if (memberCodes == null || memberCodes.Count == 0)
            return new List<string>();

        return await Members.Current()
            .Where(m => memberCodes.Contains(m.MemberCode) && m.MemberType == memberType && !m.Deleted)
            .Select(m => m.RoleCode)
            .Distinct()
            .ToListAsync();
    }

    public void AddMember(RoleMember entity)
    {
        AddVersioned(entity);
    }

    public async Task DeleteMemberAsync(string roleCode, string memberCode, RoleMember.MemberTypeEnum memberType)
    {
        var member = await Members
            .FirstOrDefaultAsync(m => m.RoleCode == roleCode && m.MemberCode == memberCode && m.MemberType == memberType && !m.Deleted);
        if (member != null)
        {
            DeleteVersioned(member);
        }
    }

    public void AddMenu(RoleMenu entity)
    {
        AddVersioned(entity);
    }

    public async Task DeleteMenuAsync(string roleCode, string menuCode)
    {
        var menu = await Menus
            .FirstOrDefaultAsync(m => m.RoleCode == roleCode && m.MenuCode == menuCode && !m.Deleted);
        if (menu != null)
        {
            DeleteVersioned(menu);
        }
    }

    public async Task DeleteAllMenusAsync(string roleCode)
    {
        var menus = await Menus.Current()
            .Where(m => m.RoleCode == roleCode && !m.Deleted)
            .ToListAsync();
        foreach (var menu in menus)
        {
            DeleteVersioned(menu);
        }
    }
}

