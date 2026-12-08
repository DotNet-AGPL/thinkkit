using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Identity.Aggregates.MenuAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.Identity;

/// <summary>菜单仓库实现</summary>
[Scoped(typeof(IMenuRepository))]
public class MenuRepository : RepositoryBase<Menu>, IMenuRepository
{
    public MenuRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    public async Task<List<Menu>> GetTreeAsync()
    {
        return await Entities.Current().Where(m => m.Status && !m.Deleted)
            .OrderBy(m => m.Sort)
            .ToListAsync();
    }

    public async Task<List<Menu>> GetTreeAllAsync()
    {
        return await Entities.Current().Where(m => !m.Deleted)
            .OrderBy(m => m.Sort)
            .ToListAsync();
    }

    public async Task<List<Menu>> GetChildrenAsync(string? parentCode)
    {
        return await Entities.Current()
            .Where(m => m.ParentCode == parentCode && !m.Deleted)
            .OrderBy(m => m.Sort)
            .ToListAsync();
    }

    public async Task<List<Menu>> GetByTypeAsync(string menuType)
    {
        if (Enum.TryParse<Menu.MenuTypeEnum>(menuType, true, out var menuTypeEnum))
        {
            return await Entities.Current()
                .Where(m => m.MenuType == menuTypeEnum && !m.Deleted)
                .OrderBy(m => m.Sort)
                .ToListAsync();
        }
        return new List<Menu>();
    }

    public Task<Menu?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);

    public async Task<List<Menu>> GetAllEnabledAsync()
    {
        return await Entities.Current()
            .Where(m => m.Status && !m.Deleted)
            .OrderBy(m => m.Sort)
            .ToListAsync();
    }

    public async Task<List<Menu>> GetByCodesAsync(List<string> codes)
    {
        if (codes == null || codes.Count == 0)
            return new List<Menu>();

        return await Entities.Current()
            .Where(m => codes.Contains(m.Code) && !m.Deleted)
            .ToListAsync();
    }

    public async Task<List<string>> GetAllPermissionsAsync()
    {
        return await Entities.Current()
            .Where(m => m.Status && !m.Deleted && m.Permission != null && m.Permission != "")
            .Select(m => m.Permission!)
            .Distinct()
            .ToListAsync();
    }
}

