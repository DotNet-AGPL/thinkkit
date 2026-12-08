using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Common;
using Domain.Identity.Aggregates.DepartmentAggregate;

namespace Infrastructure.Persistence.Repositories.Identity;

/// <summary>部门仓库实现（拉链：Department 查询一律限定当前版本 .Current()）</summary>
[Scoped(typeof(IDepartmentRepository))]
public class DepartmentRepository : RepositoryBase<Department>, IDepartmentRepository
{
    public DepartmentRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    private DbSet<Post> Posts => _dbContext.Set<Post>();

    /// <summary>删除部门时级联：软删除该部门下的岗位（子表）</summary>
    protected override void CascadeDeleteChildren(Department department)
    {
        foreach (var post in Posts.Current().Where(p => p.DeptCode == department.Code).ToList())
            DeleteVersioned(post);
    }

    public async Task<List<Department>> GetTreeAsync()
    {
        return await Entities.Current().Where(d => d.Status == Department.StatusEnum.ENABLED)
            .OrderBy(d => d.Sort)
            .ToListAsync();
    }

    public async Task<List<Department>> GetTreeAllAsync()
    {
        return await Entities.Current().OrderBy(d => d.Sort).ThenBy(d => d.Id).ToListAsync();
    }

    public async Task<List<Department>> GetChildrenAsync(string parentCode)
    {
        return await Entities.Current()
            .Where(d => (d.ParentCode ?? "") == parentCode)
            .OrderBy(d => d.Sort)
            .ToListAsync();
    }

    public async Task<List<Department>> GetByOrgTypeAsync(string orgType)
    {
        if (Enum.TryParse<Department.OrgTypeEnum>(orgType, true, out var orgTypeEnum))
        {
            return await Entities.Current()
                .Where(d => d.OrgType == orgTypeEnum)
                .OrderBy(d => d.Sort)
                .ToListAsync();
        }
        return new List<Department>();
    }

    public async Task<List<Department>> GetMasterOrgsAsync()
    {
        return await Entities.Current()
            .Where(d => d.IsMasterOrg && d.Status == Department.StatusEnum.ENABLED)
            .OrderBy(d => d.Sort)
            .ToListAsync();
    }

    public Task<Department?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);

    public async Task<List<Department>> GetByCodesAsync(List<string> codes)
    {
        if (codes == null || codes.Count == 0)
            return new List<Department>();

        return await Entities.Current()
            .Where(d => codes.Contains(d.Code) && !d.Deleted)
            .ToListAsync();
    }

    public async Task<List<Department>> GetByLeaderCodeAsync(string leaderCode)
    {
        return await Entities.Current().Where(d => d.LeaderCode == leaderCode).ToListAsync();
    }

    public async Task<bool> ExistsByNameAndParentCodeAsync(string name, string parentCode, string? excludeCode)
    {
        return await Entities.Current().AnyAsync(d =>
            d.Name == name
            && (d.ParentCode ?? "") == parentCode
            && (excludeCode == null || d.Code != excludeCode));
    }

    public async Task<bool> ExistsByCodeAsync(string code, string? excludeCode)
    {
        return await Entities.Current().AnyAsync(d => d.Code == code && (excludeCode == null || d.Code != excludeCode));
    }

    public async Task<int> GetMaxSortByParentCodeAsync(string parentCode)
    {
        var max = await Entities.Current()
            .Where(d => (d.ParentCode ?? "") == parentCode)
            .Select(d => (int?)d.Sort)
            .MaxAsync();
        return max ?? 0;
    }

    public async Task<List<string>> GetChildDeptCodesAsync(string deptCode)
    {
        if (string.IsNullOrEmpty(deptCode))
            return new List<string>();

        var all = await Entities.Current()
            .Select(d => new { d.Code, d.ParentCode })
            .ToListAsync();

        var childrenMap = all
            .Where(d => !string.IsNullOrEmpty(d.ParentCode))
            .GroupBy(d => d.ParentCode!)
            .ToDictionary(g => g.Key, g => g.Select(x => x.Code).ToList());

        var result = new List<string>();
        var queue = new Queue<string>();
        queue.Enqueue(deptCode);

        while (queue.Count > 0)
        {
            var current = queue.Dequeue();
            if (childrenMap.TryGetValue(current, out var children))
            {
                result.AddRange(children);
                foreach (var child in children)
                    queue.Enqueue(child);
            }
        }

        return result;
    }

    public async Task UpdateChildrenAncestorsAsync(string oldAncestorsPrefix, string newAncestorsPrefix)
    {
        var children = await Entities.Current()
            .Where(d => d.Ancestors != null && d.Ancestors.StartsWith(oldAncestorsPrefix))
            .ToListAsync();

        foreach (var child in children)
        {
            var next = child.Copy();
            next.Ancestors = newAncestorsPrefix + child.Ancestors!.Substring(oldAncestorsPrefix.Length);
            Update(child, next);   // 关旧开新
        }
    }

    public async Task<List<Department>> GetByOrgCodeAsync(string orgCode)
    {
        var org = await GetByCodeAsync(orgCode);
        if (org == null)
            return new List<Department>();

        var prefix = string.IsNullOrEmpty(org.Ancestors) ? org.Code : org.Ancestors + "," + org.Code;
        return await Entities.Current()
            .Where(d => (d.Ancestors != null && d.Ancestors.StartsWith(prefix)) || d.Code == orgCode)
            .OrderBy(d => d.Sort)
            .ToListAsync();
    }

    public async Task<List<Post>> GetPostsAsync(string deptCode)
    {
        return await Posts.Current()
            .Where(p => p.DeptCode == deptCode && !p.Deleted)
            .OrderBy(p => p.Sort)
            .ToListAsync();
    }

    public async Task<List<string>> GetPostCategoriesAsync()
    {
        return await Posts.Current()
            .Where(p => !p.Deleted && p.Category != null && p.Category != "")
            .Select(p => p.Category!)
            .Distinct()
            .ToListAsync();
    }

    public async Task<int> GetMaxPostSortByDeptCodeAsync(string deptCode)
    {
        var max = await Posts.Current()
            .Where(p => p.DeptCode == deptCode && !p.Deleted)
            .Select(p => (int?)p.Sort)
            .MaxAsync();
        return max ?? 0;
    }

    public async Task<List<Post>> GetPostsByCodesAsync(List<string> codes)
    {
        if (codes == null || codes.Count == 0)
            return new List<Post>();
        return await Posts.Current().Where(p => codes.Contains(p.Code) && !p.Deleted).ToListAsync();
    }

    public async Task<Post?> GetPostByCodeAsync(string code)
    {
        return await Posts.Current().FirstOrDefaultAsync(p => p.Code == code && !p.Deleted);
    }

    public void AddPost(Post entity)
    {
        AddVersioned(entity);
    }

    public void UpdatePost(Post old, Post updated)
    {
        UpdateVersioned(old, updated);
    }

    public void DeletePost(Post entity)
    {
        DeleteVersioned(entity);
    }
}
