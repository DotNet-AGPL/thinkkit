using System.Security.Claims;
using Application.Storage.PersonalFile.Services;
using Domain.Common;
using Domain.Storage.Aggregates.PersonalFileAggregate;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Repositories.Storage;
using Microsoft.AspNetCore.Http;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.Extensions.DependencyInjection;

namespace UnitTest;

/// <summary>
/// 个人文件访问边界：超管可访问全部，普通用户仅限本人。
/// 不可访问时统一按「不存在」处理（detail 返回 null，写操作 404）。
/// </summary>
public class PersonalFileAccessTests
{
    private static (ServiceProvider provider, SqliteConnection conn) BuildDb()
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

    private static PersonalFileAppService CreateService(AppDbContext db, string userCode, bool isAdmin)
    {
        var identity = new ClaimsIdentity(
        [
            new Claim("userCode", userCode),
            new Claim("isAdmin", isAdmin ? "true" : "false")
        ], "Test");

        return new PersonalFileAppService(
            new PersonalFileRepository(db),
            new DirectUnitOfWork(db),
            new HttpContextAccessor { HttpContext = new DefaultHttpContext { User = new ClaimsPrincipal(identity) } });
    }

    private static PersonalFile Seed(AppDbContext db, string owner, string remark)
    {
        var repo = new PersonalFileRepository(db);
        var entity = new PersonalFile { FileData = "file-" + remark, Remark = remark, CreateByCode = owner };
        repo.Add(entity);
        db.SaveChanges();
        return entity;
    }

    [Fact]
    public async Task 本人可读自己的文件()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var mine = Seed(db, "U_A", "A的");

            var result = await CreateService(db, "U_A", isAdmin: false).GetByCodeAsync(mine.Code);

            Assert.NotNull(result);
        }
    }

    [Fact]
    public async Task 普通用户读不到他人文件()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var other = Seed(db, "U_A", "A的");

            var result = await CreateService(db, "U_B", isAdmin: false).GetByCodeAsync(other.Code);

            Assert.Null(result);
        }
    }

    [Fact]
    public async Task 超管也只能读自己的文件()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var other = Seed(db, "U_A", "A的");

            var result = await CreateService(db, "ADMIN001", isAdmin: true).GetByCodeAsync(other.Code);

            Assert.Null(result);
        }
    }

    [Fact]
    public async Task 列表仅当前登录人_超管也不例外()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            Seed(db, "U_A", "A的");
            Seed(db, "U_B", "B的");

            var mine = await CreateService(db, "U_A", isAdmin: false).GetPagedAsync(1, 10, null);
            var admin = await CreateService(db, "ADMIN001", isAdmin: true).GetPagedAsync(1, 10, null);

            Assert.Equal(1, mine.Total);
            Assert.Equal(0, admin.Total);
        }
    }

    [Fact]
    public async Task 普通用户删不掉他人文件()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var other = Seed(db, "U_A", "A的");

            var ex = await Assert.ThrowsAsync<BusinessException>(
                () => CreateService(db, "U_B", isAdmin: false).DeleteAsync(other.Code));

            Assert.Equal(StatusCodes.Status404NotFound, ex.Code);
        }
    }

    [Fact]
    public async Task 超管也删不掉他人文件()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var other = Seed(db, "U_A", "A的");

            var ex = await Assert.ThrowsAsync<BusinessException>(
                () => CreateService(db, "ADMIN001", isAdmin: true).DeleteAsync(other.Code));

            Assert.Equal(StatusCodes.Status404NotFound, ex.Code);
        }
    }

    private sealed class DirectUnitOfWork(AppDbContext db) : IUnitOfWork
    {
        public Task<int> CommitAsync() => db.SaveChangesAsync();

        public int Commit() => db.SaveChanges();
    }
}
