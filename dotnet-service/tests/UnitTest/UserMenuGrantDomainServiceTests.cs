using Domain.Identity.Aggregates.MenuAggregate;
using Domain.Identity.Aggregates.RoleAggregate;
using Domain.Identity.Aggregates.UserAggregate;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Repositories.Identity;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.Extensions.DependencyInjection;

namespace UnitTest;

/// <summary>
/// 用户菜单授权领域服务：超管直通、直接角色闭包、部门继承角色。
/// </summary>
public class UserMenuGrantDomainServiceTests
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

    private static void SeedMenus(AppDbContext db)
    {
        db.Set<Menu>().AddRange(
            new Menu { Code = "SYSTEM", Name = "系统管理", ParentCode = "", MenuType = Menu.MenuTypeEnum.DIRECTORY, Sort = 6, Status = true },
            new Menu { Code = "SYS_NOTICE", Name = "系统公告", ParentCode = "SYSTEM", MenuType = Menu.MenuTypeEnum.MENU, Sort = 4, Status = true, Permission = "sys:notice" },
            new Menu { Code = "SYS_USER", Name = "用户管理", ParentCode = "SYSTEM", MenuType = Menu.MenuTypeEnum.MENU, Sort = 5, Status = true, Permission = "sys:user" },
            new Menu { Code = "DISABLED", Name = "停用菜单", ParentCode = "", MenuType = Menu.MenuTypeEnum.MENU, Sort = 9, Status = false, Permission = "disabled:perm" });
        db.SaveChanges();
    }

    private static void SeedUser(AppDbContext db, string code, bool isAdmin = false)
    {
        db.Set<User>().Add(new User { Code = code, UserName = code, IsAdmin = isAdmin });
        db.SaveChanges();
    }

    private static void SeedRoleWithMenus(AppDbContext db, string roleCode, params string[] menuCodes)
    {
        db.Set<Role>().Add(new Role { Code = roleCode, Name = roleCode, Status = true });
        foreach (var menuCode in menuCodes)
            db.Set<RoleMenu>().Add(new RoleMenu { Code = $"{roleCode}-{menuCode}", RoleCode = roleCode, MenuCode = menuCode });
        db.SaveChanges();
    }

    private static UserMenuGrantDomainService CreateService(AppDbContext db)
        => new(new RoleRepository(db), new MenuRepository(db), new UserRepository(db));

    private static void SeedRoleWithHome(AppDbContext db, string roleCode, string? homeMenuCode)
    {
        db.Set<Role>().Add(new Role { Code = roleCode, Name = roleCode, Status = true, HomeMenuCode = homeMenuCode });
        db.SaveChanges();
    }

    [Fact]
    public async Task 首页菜单_取首个有效配置()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            SeedMenus(db);
            SeedUser(db, "U004");
            SeedRoleWithHome(db, "R4", "SYS_NOTICE");
            db.Set<RoleMember>().Add(new RoleMember { Code = "RM4", RoleCode = "R4", MemberCode = "U004", MemberType = RoleMember.MemberTypeEnum.USER });
            db.SaveChanges();

            var menu = await CreateService(db).GetUserHomeMenuAsync("U004");

            Assert.NotNull(menu);
            Assert.Equal("SYS_NOTICE", menu!.Code);
        }
    }

    [Fact]
    public async Task 首页菜单_指向禁用菜单时返回空()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            SeedMenus(db);
            SeedUser(db, "U005");
            SeedRoleWithHome(db, "R5", "DISABLED");
            db.Set<RoleMember>().Add(new RoleMember { Code = "RM5", RoleCode = "R5", MemberCode = "U005", MemberType = RoleMember.MemberTypeEnum.USER });
            db.SaveChanges();

            var menu = await CreateService(db).GetUserHomeMenuAsync("U005");

            Assert.Null(menu);
        }
    }

    [Fact]
    public async Task 超管_直属全部启用权限()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            SeedMenus(db);
            SeedUser(db, "ADMIN001", isAdmin: true);

            var permissions = await CreateService(db).GetUserPermissionsAsync("ADMIN001");

            Assert.Contains("sys:notice", permissions);
            Assert.Contains("sys:user", permissions);
            Assert.DoesNotContain("disabled:perm", permissions);   // 禁用菜单不授权
        }
    }

    [Fact]
    public async Task 普通用户_仅角色闭包内的权限()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            SeedMenus(db);
            SeedUser(db, "U001");
            SeedRoleWithMenus(db, "R1", "SYS_NOTICE");
            db.Set<RoleMember>().Add(new RoleMember { Code = "RM1", RoleCode = "R1", MemberCode = "U001", MemberType = RoleMember.MemberTypeEnum.USER });
            db.SaveChanges();

            var service = CreateService(db);
            var permissions = await service.GetUserPermissionsAsync("U001");
            var menus = await service.GetUserMenusAsync("U001");

            Assert.Equal(["sys:notice"], permissions);                       // 不泄漏同目录的 sys:user
            Assert.Equal(["SYSTEM", "SYS_NOTICE"], menus.Select(m => m.Code).OrderBy(c => c, StringComparer.Ordinal));
        }
    }

    [Fact]
    public async Task 部门继承角色_可拿到权限()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            SeedMenus(db);
            SeedUser(db, "U002");
            SeedRoleWithMenus(db, "R2", "SYS_USER");
            db.Set<RoleMember>().Add(new RoleMember { Code = "RM2", RoleCode = "R2", MemberCode = "D001", MemberType = RoleMember.MemberTypeEnum.DEPARTMENT });
            db.Set<UserDepartment>().Add(new UserDepartment { Code = "UD1", UserCode = "U002", DeptCode = "D001" });
            db.SaveChanges();

            var permissions = await CreateService(db).GetUserPermissionsAsync("U002");

            Assert.Equal(["sys:user"], permissions);
        }
    }

    [Fact]
    public async Task 无角色_无权限()
    {
        var (provider, conn) = BuildDb();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            SeedMenus(db);
            SeedUser(db, "U003");

            var service = CreateService(db);

            Assert.Empty(await service.GetUserPermissionsAsync("U003"));
            Assert.Empty(await service.GetUserMenusAsync("U003"));
        }
    }
}
