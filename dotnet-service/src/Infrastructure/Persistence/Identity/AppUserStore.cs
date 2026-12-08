using Microsoft.AspNetCore.Identity;
using Microsoft.AspNetCore.Identity.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore;
using Domain.Common;
using Domain.Identity.Aggregates.UserAggregate;

namespace Infrastructure.Persistence.Identity;

/// <summary>
/// Identity 用户存储：所有查询限定“当前版本且未删除”。
/// 全局查询过滤器只保留数据权限行过滤，UserManager 不经过仓储，
/// 因此这里显式使用 <see cref="QueryableExtensions.Current{T}"/>。
/// </summary>
public sealed class AppUserStore : UserOnlyStore<User, AppDbContext, long>
{
    public AppUserStore(AppDbContext context, IdentityErrorDescriber? describer = null)
        : base(context, describer)
    {
    }

    public override Task<User?> FindByNameAsync(
        string normalizedUserName, CancellationToken cancellationToken = default)
        => Users.Current().FirstOrDefaultAsync(
            u => u.NormalizedUserName == normalizedUserName, cancellationToken);

    public override Task<User?> FindByEmailAsync(
        string normalizedEmail, CancellationToken cancellationToken = default)
        => Users.Current().FirstOrDefaultAsync(
            u => u.NormalizedEmail == normalizedEmail, cancellationToken);

    public override Task<User?> FindByIdAsync(
        string userId, CancellationToken cancellationToken = default)
    {
        if (!long.TryParse(userId, out var id))
            return Task.FromResult<User?>(null);

        return Users.Current().FirstOrDefaultAsync(u => u.Id == id, cancellationToken);
    }
}
