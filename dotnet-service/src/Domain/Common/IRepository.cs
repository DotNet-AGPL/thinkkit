namespace Domain.Common;

/// <summary>泛型仓库接口</summary>
public interface IRepository<T> where T : class, IBaseEntity
{
    /// <summary>根据ID获取实体</summary>
    Task<T?> GetByIdAsync(long id);

    /// <summary>分页查询</summary>
    Task<PageResult<T>> GetPagedAsync(int page, int size);

    /// <summary>获取可组合查询（数据权限行过滤仍生效；版本/删除请配合 <c>Current()</c>）</summary>
    IQueryable<T> GetQueryable();

    /// <summary>新增（仅新实体；版本化新增请用 <see cref="Update"/>)</summary>
    void Add(T entity);

    /// <summary>
    /// 关旧开新（原子）：关闭当前行 <paramref name="old"/>，并把 <paramref name="updated"/> 作为新版本行入库。
    /// <code>var old = await repo.GetByCodeAsync(code); var next = old.Copy(); dto.ApplyTo(next); repo.Update(old, next);</code>
    /// </summary>
    void Update(T old, T updated);

    /// <summary>删除：原地软删除（Deleted=true + UpdateTime=now；不新增版本行）</summary>
    void Delete(T entity);
}
