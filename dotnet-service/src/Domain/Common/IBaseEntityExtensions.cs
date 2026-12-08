namespace Domain.Common;

/// <summary>实体公共行为扩展</summary>
public static class BaseEntityExtensions
{
    /// <summary>
    /// 原地软删除：只置 <see cref="IBaseEntity.Deleted"/> 与 <see cref="IBaseEntity.UpdateTime"/>，
    /// 版本字段（<c>Uid/ValidFrom/ValidTo</c>）保持不变。
    /// <para>说明：删除是"实体级状态"（与 CreateTime/CreateByCode 同类），不产生新版本；
    /// 查询当前版本仍靠 <c>.Current()</c>（显式过滤 <c>ValidTo</c>/<c>Deleted</c>）。</para>
    /// </summary>
    public static void SoftDelete(this IBaseEntity entity)
    {
        entity.Deleted = true;
        entity.UpdateTime = DateTime.Now;
    }
}
