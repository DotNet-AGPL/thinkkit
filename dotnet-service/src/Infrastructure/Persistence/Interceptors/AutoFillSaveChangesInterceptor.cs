using Microsoft.AspNetCore.Http;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.ChangeTracking;
using Microsoft.EntityFrameworkCore.Diagnostics;
using Domain.Common;

namespace Infrastructure.Persistence.Interceptors;

/// <summary>自动填充拦截器</summary>
[Scoped(typeof(AutoFillSaveChangesInterceptor))]
public class AutoFillSaveChangesInterceptor : SaveChangesInterceptor
{
    private readonly IHttpContextAccessor _httpContextAccessor;

    public AutoFillSaveChangesInterceptor(IHttpContextAccessor httpContextAccessor)
    {
        _httpContextAccessor = httpContextAccessor;
    }

    public override InterceptionResult<int> SavingChanges(DbContextEventData eventData, InterceptionResult<int> result)
    {
        AutoFill(eventData.Context);
        return base.SavingChanges(eventData, result);
    }

    public override async ValueTask<InterceptionResult<int>> SavingChangesAsync(DbContextEventData eventData, InterceptionResult<int> result, CancellationToken cancellationToken = default)
    {
        AutoFill(eventData.Context);
        return await base.SavingChangesAsync(eventData, result, cancellationToken);
    }

    private void AutoFill(DbContext? context)
    {
        if (context == null) return;

        var now = DateTime.Now;
        var currentUserCode = GetCurrentUserCode();

        foreach (var entry in context.ChangeTracker.Entries())
        {
            var entity = entry.Entity;

            switch (entry.State)
            {
                case EntityState.Added:
                    if (entity is IBaseEntity addedBase)
                    {
                        // 拉链：fill-if-default —— 版本新行的 CreateTime/UpdateTime/ValidFrom 由仓储带入（继承值/版本起点），此处不覆盖；
                        // 也兜底覆盖"不经仓储直接 Add"的行（如 OperationLog 拦截器）
                        if (addedBase.CreateTime == default) addedBase.CreateTime = now;
                        if (addedBase.ValidFrom == default) addedBase.ValidFrom = now;
                        if (addedBase.UpdateTime == default) addedBase.UpdateTime = now;
                        // Deleted 不在此处理：新建默认 false、删除由 SoftDelete 置 true
                    }
                    FillCreateBy(entity, currentUserCode);
                    FillUpdateBy(entity, currentUserCode);
                    break;
                case EntityState.Modified:
                    // 拉链：关闭行（仅 ValidTo 变更）历史不可变，不刷 UpdateTime/UpdateByCode
                    if (IsVersionCloseOnly(entry))
                        break;
                    if (entity is IBaseEntity modifiedBase)
                        modifiedBase.UpdateTime = now;
                    FillUpdateBy(entity, currentUserCode);
                    break;
            }
        }
    }

    /// <summary>是否为"仅关闭行"：除 ValidTo 外无其它列变更（拉链关闭动作）</summary>
    private static bool IsVersionCloseOnly(EntityEntry entry)
    {
        foreach (var p in entry.Properties)
        {
            if (!p.IsModified) continue;
            if (p.Metadata.Name == nameof(IBaseEntity.ValidTo)) continue;
            return false;
        }
        return true;
    }

    private string? GetCurrentUserCode()
    {
        return _httpContextAccessor.HttpContext?.User?.FindFirst("userCode")?.Value;
    }

    private static void FillCreateBy(object entity, string? userCode)
    {
        if (userCode is null) return;
        if (entity is IBaseEntity baseEntity && baseEntity.CreateByCode is null)
            baseEntity.CreateByCode = userCode;
    }

    private static void FillUpdateBy(object entity, string? userCode)
    {
        if (userCode is null) return;
        if (entity is IBaseEntity baseEntity)
            baseEntity.UpdateByCode = userCode;
    }
}