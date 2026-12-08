using Domain.Common;

namespace Domain.Identity.Aggregates.UserAggregate;

/// <summary>用户仓库接口</summary>
public interface IUserRepository : IRepository<User>
{
    /// <summary>根据用户名获取用户</summary>
    Task<User?> GetByUsernameAsync(string username);

    /// <summary>检查用户名是否存在</summary>
    Task<bool> ExistsByUsernameAsync(string username);

    /// <summary>根据编码获取用户</summary>
    Task<User?> GetByCodeAsync(string code);

    /// <summary>按编码列表批量获取用户</summary>
    Task<List<User>> GetByCodesAsync(List<string> codes);

    /// <summary>获取所有启用用户（按登录名排序，用于负责人下拉）</summary>
    Task<List<User>> GetEnabledUsersAsync();

    /// <summary>获取用户部门列表</summary>
    Task<List<UserDepartment>> GetUserDepartmentsByCodeAsync(string userCode);

    /// <summary>按用户编码列表批量获取用户部门列表</summary>
    Task<List<UserDepartment>> GetUserDepartmentsByCodesAsync(List<string> userCodes);

    /// <summary>按部门编码列表获取用户编码列表</summary>
    Task<List<string>> GetUserCodesByDeptCodesAsync(List<string> deptCodes);

    /// <summary>添加用户部门</summary>
    void AddDepartment(UserDepartment entity);

    /// <summary>关旧开新：更新用户部门</summary>
    void UpdateDepartment(UserDepartment old, UserDepartment updated);

    /// <summary>删除用户部门</summary>
    void DeleteDepartment(UserDepartment entity);
}
