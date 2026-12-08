using Domain.Common;

namespace Domain.Identity.Aggregates.DepartmentAggregate;

/// <summary>部门仓库接口</summary>
public interface IDepartmentRepository : IRepository<Department>
{
    /// <summary>获取部门树（仅启用，按排序）</summary>
    Task<List<Department>> GetTreeAsync();

    /// <summary>获取完整部门树（含禁用，按排序）</summary>
    Task<List<Department>> GetTreeAllAsync();

    /// <summary>按父编码获取子部门</summary>
    Task<List<Department>> GetChildrenAsync(string parentCode);

    /// <summary>按组织类型获取部门</summary>
    Task<List<Department>> GetByOrgTypeAsync(string orgType);

    /// <summary>获取所有主组织</summary>
    Task<List<Department>> GetMasterOrgsAsync();

    /// <summary>按编码获取部门</summary>
    Task<Department?> GetByCodeAsync(string code);

    /// <summary>按编码列表批量获取部门</summary>
    Task<List<Department>> GetByCodesAsync(List<string> codes);

    /// <summary>按负责人编码获取部门</summary>
    Task<List<Department>> GetByLeaderCodeAsync(string leaderCode);

    /// <summary>检查同一父部门下名称是否已存在</summary>
    Task<bool> ExistsByNameAndParentCodeAsync(string name, string parentCode, string? excludeCode);

    /// <summary>检查编码是否已存在</summary>
    Task<bool> ExistsByCodeAsync(string code, string? excludeCode);

    /// <summary>获取指定父部门下的最大排序号</summary>
    Task<int> GetMaxSortByParentCodeAsync(string parentCode);

    /// <summary>获取子部门编码列表（迭代，不含自身）</summary>
    Task<List<string>> GetChildDeptCodesAsync(string deptCode);

    /// <summary>批量更新子部门祖级路径</summary>
    Task UpdateChildrenAncestorsAsync(string oldAncestorsPrefix, string newAncestorsPrefix);

    /// <summary>根据组织编码获取该组织及其所有子部门</summary>
    Task<List<Department>> GetByOrgCodeAsync(string orgCode);

    /// <summary>获取岗位列表</summary>
    Task<List<Post>> GetPostsAsync(string deptCode);

    /// <summary>获取全部岗位分类</summary>
    Task<List<string>> GetPostCategoriesAsync();

    /// <summary>获取指定部门下岗位的最大排序号</summary>
    Task<int> GetMaxPostSortByDeptCodeAsync(string deptCode);

    /// <summary>按岗位编码列表批量获取岗位</summary>
    Task<List<Post>> GetPostsByCodesAsync(List<string> codes);

    /// <summary>按编码获取岗位</summary>
    Task<Post?> GetPostByCodeAsync(string code);

    /// <summary>添加岗位</summary>
    void AddPost(Post entity);

    /// <summary>关旧开新：更新岗位</summary>
    void UpdatePost(Post old, Post updated);

    /// <summary>删除岗位</summary>
    void DeletePost(Post entity);
}
