using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories;

/// <summary>
/// 泛型仓库基类（拉链/版本化）。
/// 约束 <c>T : ICopyable&lt;T&gt;</c> —— 保证每个实体可 <c>Copy()</c>（业务层"关旧开新"需用副本；编译期强制）。
/// <para>
/// 约定（业务层写法）：<c>var old = await repo.GetByCodeAsync(code); var next = old.Copy(); dto.ApplyTo(next); repo.Update(old, next);</c>
/// —— 改的是副本 <c>next</c>，<c>old</c> 保持原样（历史版本）。
/// </para>
/// <b>Update(old, next)</b> = 关旧行 + 开新行（一次原子操作）；<b>Add(entity)</b> = 仅新增新实体；<b>Delete(entity)</b> = 原地软删除。
/// 子表写请用对应仓库的 <c>UpdateXxx(old, next)</c> / <c>AddXxx(entity)</c> / <c>DeleteXxx(old)</c>。
/// </summary>
public abstract class RepositoryBase<T> : IRepository<T> where T : class, IBaseEntity, ICopyable<T>
{
    protected readonly AppDbContext _dbContext;

    protected RepositoryBase(AppDbContext dbContext)
    {
        _dbContext = dbContext;
    }

    protected DbSet<T> Entities => _dbContext.Set<T>();

    public IQueryable<T> GetQueryable()
    {
        return Entities;
    }

    public async Task<T?> GetByIdAsync(long id)
    {
        // 注意：FindAsync 会绕过全局查询过滤器（行权限不生效）；下方按 ValidTo/Deleted 自行回退到当前版本。
        var entity = await Entities.FindAsync(id);
        if (entity is null)
            return null;

        // 已是“当前且未删除”的版本：直接返回（常规路径）。
        if (entity.ValidTo is null && !entity.Deleted)
            return entity;

        // 命中历史版本（已关闭）或已删除行时，按 Uid 回到当前有效版本：
        // - 版本化更新后物理 Id 会变化，旧 Id 指向已关闭的历史行；
        // - 若不回溯，用旧 Id/已删除 Id 再 Update 会因同 Uid 的开放行仍存在而触发唯一约束冲突。
        // 若该聚合已被删除或无开放版本，则返回 null。
        var uid = entity.Uid;
        return await Entities.Current().FirstOrDefaultAsync(e => e.Uid == uid && !e.Deleted);
    }

    /// <summary>按业务编码取“当前版本且未删除”（<c>Current()</c> 已含 ValidTo/Deleted 两种语义）。
    /// 供各具体仓库的 <c>GetByCodeAsync</c> 一行委托，统一版本化语义。</summary>
    protected async Task<T?> GetCurrentByCodeAsync(string code)
        => await Entities.Current().FirstOrDefaultAsync(e => e.Code == code);

    public async Task<PageResult<T>> GetPagedAsync(int page, int size)
    {
        size = Math.Min(size, 500);
        var query = Entities.Current();
        var total = await query.CountAsync();
        var records = await query
            .Skip((page - 1) * size)
            .Take(size)
            .ToListAsync();

        return new PageResult<T>
        {
            Records = records,
            Total = total,
            Size = size,
            Current = page
        };
    }

    /// <summary>新增（仅新实体；版本化新增请用 <see cref="Update"/>)</summary>
    public void Add(T entity) => AddVersioned(entity);

    /// <summary>关旧开新：关闭当前行 <paramref name="old"/>，并以 <paramref name="updated"/> 作为新版本行入库</summary>
    public void Update(T old, T updated) => UpdateVersioned(old, updated);

    /// <summary>删除：先级联软删除本聚合的子表（子类覆盖钩子），再原地软删除主表</summary>
    public void Delete(T entity)
    {
        CascadeDeleteChildren(entity);
        DeleteVersioned(entity);
    }

    // ==================== 拉链（版本化）通用助手 ====================

    /// <summary>新增：初始化版本字段（Uid 默认已由属性初始化器生成；Code 为空则由实体规则生成）</summary>
    protected void AddVersioned<TEntity>(TEntity entity) where TEntity : class, IBaseEntity
    {
        if (entity.Uid == Guid.Empty) entity.Uid = Guid.NewGuid();
        if (string.IsNullOrEmpty(entity.Code)) entity.Code = entity.GenerateCode();

        entity.Id = 0;                                // 物理行标识：每版本新 Id
        if (entity.ValidFrom == default)
            entity.ValidFrom = DateTime.Now;       // 版本起点
        entity.UpdateTime = entity.ValidFrom;         // UpdateTime 与版本起点一致
        entity.ValidTo = null;                        // 当前行

        _dbContext.Set<TEntity>().Add(entity);
    }

    /// <summary>批量入库</summary>
    protected void AddRangeVersioned<TEntity>(IEnumerable<TEntity> entities) where TEntity : class, IBaseEntity
    {
        foreach (var e in entities) AddVersioned(e);
    }

    /// <summary>
    /// 关旧开新（原子）：关闭当前行 <paramref name="old"/>（仅置 <c>ValidTo=now</c>，其余列一律不动），
    /// 并把 <paramref name="updated"/> 作为<b>新版本行</b>入库
    /// （<c>Id=0</c>、<c>UpdateTime=ValidFrom=old.ValidTo</c>、<c>ValidTo=null</c>，同 <c>Uid</c>）。
    /// </summary>
    protected void UpdateVersioned<TEntity>(TEntity old, TEntity updated)
        where TEntity : class, IBaseEntity
    {
        if (_dbContext.Entry(old).State == EntityState.Detached)
            throw new InvalidOperationException(
                "Update 需传入已加载（被跟踪）的当前行 old；请先 Get 再更新。");
        if (ReferenceEquals(old, updated))
            throw new InvalidOperationException(
                "Update 需传入 old.Copy() 生成的副本（next），不能把 old 同时当作新版本。");

        var now = DateTime.Now;

        old.ValidTo = now;              // 关旧行（仅此列变更 → EF 只 UPDATE 这一列）

        updated.Id = 0;                 // 新行：重置物理标识
        updated.ValidFrom = now;        // 无缝衔接：next.ValidFrom = old.ValidTo
        updated.UpdateTime = now;
        updated.ValidTo = null;         // 当前行

        _dbContext.Set<TEntity>().Add(updated);
    }

    /// <summary>删除主表前的级联钩子：子类覆盖以软删除本聚合的<b>子表</b>（默认无子表）。
    /// 注：仅"同一聚合内的子实体"级联；独立聚合之间的<b>逻辑关联</b>（靠 Code 引用）不在此列。</summary>
    protected virtual void CascadeDeleteChildren(T entity) { }

    /// <summary>删除：原地软删除（只改 <c>Deleted</c>/<c>UpdateTime</c>；版本字段不变）</summary>
    protected void DeleteVersioned<TEntity>(TEntity entity) where TEntity : class, IBaseEntity
    {
        entity.SoftDelete();
    }
}
