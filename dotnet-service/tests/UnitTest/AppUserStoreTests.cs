using Microsoft.AspNetCore.Identity;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.Extensions.DependencyInjection;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Identity;
using Domain.Identity.Aggregates.UserAggregate;

namespace UnitTest;

/// <summary>AppUserStore：Identity 的用户查询只返回当前版本且未删除的行。</summary>
public class AppUserStoreTests
{
    private static (ServiceProvider provider, SqliteConnection conn) Build()
    {
        var conn = new SqliteConnection("DataSource=:memory:");
        conn.Open();

        var services = new ServiceCollection();
        services.AddSingleton<IMemoryCache>(new MemoryCache(new MemoryCacheOptions()));
        services.AddScoped<AppDbContext>(sp =>
        {
            var options = new DbContextOptionsBuilder<AppDbContext>().UseSqlite(conn).Options;
            return new AppDbContext(options);
        });
        var provider = services.BuildServiceProvider();

        using var scope = provider.CreateScope();
        scope.ServiceProvider.GetRequiredService<AppDbContext>().Database.EnsureCreated();
        return (provider, conn);
    }

    [Fact]
    public async Task FindByNameAndId_OnlyReturnsCurrentRows()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var store = new AppUserStore(db, new IdentityErrorDescriber());

            var current = new User { UserName = "u_current", NormalizedUserName = "U_CURRENT", Code = "U1" };
            var deleted = new User { UserName = "u_deleted", NormalizedUserName = "U_DELETED", Code = "U2", Deleted = true };
            var history = new User { UserName = "u_history", NormalizedUserName = "U_HISTORY", Code = "U3", ValidTo = DateTime.UtcNow };

            db.Set<User>().AddRange(current, deleted, history);
            await db.SaveChangesAsync();

            Assert.NotNull(await store.FindByNameAsync("U_CURRENT"));
            Assert.Null(await store.FindByNameAsync("U_DELETED"));
            Assert.Null(await store.FindByNameAsync("U_HISTORY"));

            Assert.NotNull(await store.FindByIdAsync(current.Id.ToString()));
            Assert.Null(await store.FindByIdAsync(deleted.Id.ToString()));
            Assert.Null(await store.FindByIdAsync(history.Id.ToString()));
        }
    }
}
