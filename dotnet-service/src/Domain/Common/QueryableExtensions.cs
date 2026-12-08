namespace Domain.Common;

/// <summary>
/// 拉链（版本化）查询扩展。
/// 说明：<c>Current()</c> 取“当前版本且未删除”行（<c>ValidTo == null &amp;&amp; Deleted == false</c>），
/// 由调用点**显式**过滤（<c>_repo.GetQueryable().Current()</c>）。
/// 全局查询过滤器**只保留数据权限行过滤**；Identity 的 <c>Users</c> 查询由 <c>AppUserStore</c> 统一走 <c>Current()</c>。
/// 因此读取实体必须显式调用 <c>Current()</c>，否则会读到已删除行或历史版本。
/// 注意：<c>Current().IgnoreQueryFilters()</c> 只会绕过全局行权限过滤器，仍不会返回已删除行；
/// 若确需把“已删除的当前版本”也查出来（例如识别归档行），请用 <c>CurrentIncludingDeleted()</c>。
/// 若需要历史版本（<c>ValidTo != null</c>），直接查 <c>Entities</c> 并自行加条件。
/// </summary>
public static class QueryableExtensions
{
    /// <summary>取“当前版本且未删除”行（<c>ValidTo == null &amp;&amp; Deleted == false</c>）。</summary>
    public static IQueryable<T> Current<T>(this IQueryable<T> query) where T : IBaseEntity
        => query.Where(e => e.ValidTo == null && !e.Deleted);

    /// <summary>
    /// 取“当前版本（含已删除）”行（<c>ValidTo == null</c>）。
    /// <para>用于需要识别归档行的场景（如 AI 会话列表要隐藏已删除会话）。</para>
    /// <para>不要用它替代 <c>Current()</c> 做常规读取——那会把已删除数据带出来。</para>
    /// </summary>
    public static IQueryable<T> CurrentIncludingDeleted<T>(this IQueryable<T> query) where T : IBaseEntity
        => query.Where(e => e.ValidTo == null);
}