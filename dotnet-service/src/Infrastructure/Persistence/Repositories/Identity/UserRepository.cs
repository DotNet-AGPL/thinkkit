using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Identity.Aggregates.UserAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.Identity;

/// <summary>用户仓库实现</summary>
[Scoped(typeof(IUserRepository))]
public class UserRepository : RepositoryBase<User>, IUserRepository
{
    public UserRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    private DbSet<UserDepartment> Departments => _dbContext.Set<UserDepartment>();

    /// <summary>删除用户时级联：软删除其部门关联（子表）</summary>
    protected override void CascadeDeleteChildren(User user)
    {
        foreach (var ud in Departments.Current().Where(x => x.UserCode == user.Code).ToList())
            DeleteVersioned(ud);
    }

    public async Task<User?> GetByUsernameAsync(string username)
    {
        return await Entities.Current().FirstOrDefaultAsync(u => u.UserName == username);
    }

    public async Task<bool> ExistsByUsernameAsync(string username)
    {
        return await Entities.Current().AnyAsync(u => u.UserName == username);
    }

    public Task<User?> GetByCodeAsync(string code) => GetCurrentByCodeAsync(code);

    public async Task<List<User>> GetByCodesAsync(List<string> codes)
    {
        if (codes == null || codes.Count == 0)
            return new List<User>();
        return await Entities.Current().Where(u => codes.Contains(u.Code) && !u.Deleted).ToListAsync();
    }

    public async Task<List<User>> GetEnabledUsersAsync()
    {
        return await Entities.Current()
            .Where(u => !u.Deleted && u.Status == User.StatusEnum.ENABLED)
            .OrderBy(u => u.UserName)
            .ToListAsync();
    }

    public async Task<List<UserDepartment>> GetUserDepartmentsByCodeAsync(string userCode)
    {
        return await Departments.Current()
            .Where(ud => ud.UserCode == userCode && !ud.Deleted)
            .ToListAsync();
    }

    public async Task<List<UserDepartment>> GetUserDepartmentsByCodesAsync(List<string> userCodes)
    {
        if (userCodes.Count == 0) return new List<UserDepartment>();

        return await Departments.Current()
            .Where(ud => userCodes.Contains(ud.UserCode) && !ud.Deleted)
            .ToListAsync();
    }

    public async Task<List<string>> GetUserCodesByDeptCodesAsync(List<string> deptCodes)
    {
        if (deptCodes.Count == 0) return new List<string>();

        return await Departments.Current()
            .Where(ud => deptCodes.Contains(ud.DeptCode) && !ud.Deleted)
            .Select(ud => ud.UserCode)
            .Distinct()
            .ToListAsync();
    }

    public void AddDepartment(UserDepartment entity)
    {
        AddVersioned(entity);
    }

    public void UpdateDepartment(UserDepartment old, UserDepartment updated)
    {
        UpdateVersioned(old, updated);
    }

    public void DeleteDepartment(UserDepartment entity)
    {
        DeleteVersioned(entity);
    }
}

