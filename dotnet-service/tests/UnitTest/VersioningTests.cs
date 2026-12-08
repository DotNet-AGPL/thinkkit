using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.Extensions.DependencyInjection;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Repositories.Identity;
using Domain.Identity.Aggregates.UserAggregate;
using Domain.Common;
using Domain.Identity.Aggregates.DepartmentAggregate;

namespace UnitTest;

/// <summary>拉链（版本化）行为验证：更新应"关旧开新"（同 Uid，恰好一个 open 行）。</summary>
public class VersioningTests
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
    public async Task Update_ClosesOldAndInsertsNewVersion_SameUid()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var repo = new DepartmentRepository(db);

            // 新建
            var dept = new Department { Code = "D001", Name = "研发" };
            repo.Add(dept);
            await db.SaveChangesAsync();

            var uid = dept.Uid;
            Assert.NotEqual(Guid.Empty, uid);
            Assert.Equal(1, await db.Set<Department>().IgnoreQueryFilters().CountAsync(d => d.Uid == uid));

            // 更新 -> 关旧开新（旧行不动，改副本）
            var old = await db.Set<Department>().Current().FirstAsync(d => d.Uid == uid);
            var originalUpdateTime = old.UpdateTime;
            var next = old.Copy();
            next.Name = "研发中心";
            repo.Update(old, next);
            await db.SaveChangesAsync();

            var all = await db.Set<Department>().IgnoreQueryFilters().Where(d => d.Uid == uid).ToListAsync();
            Assert.Equal(2, all.Count);                                   // 旧(关) + 新(开)
            var closed = all.Single(d => d.ValidTo != null);
            var openVersion = all.Single(d => d.ValidTo == null);
            Assert.Equal("研发中心", openVersion.Name);
            Assert.Equal("研发", closed.Name);                            // 旧行保留旧值
            Assert.Equal(closed.ValidTo, openVersion.ValidFrom);          // 无缝衔接：next.ValidFrom == old.ValidTo
            Assert.Equal(openVersion.ValidFrom, openVersion.UpdateTime);  // 版本行 UpdateTime == ValidFrom
            Assert.NotEqual(closed.Id, openVersion.Id);                   // 每版本新物理 Id
            Assert.Equal(originalUpdateTime, closed.UpdateTime);          // 关闭行除 ValidTo 外不改（历史不可变）
            Assert.Equal(1, await db.Set<Department>().Current().CountAsync()); // 显式 .Current() 只见当前

            // 删除 -> 原地软删除（当前行 Deleted=true + UpdateTime=now；不新增版本行）
            var open = all.Single(d => d.ValidTo == null);
            repo.Delete(open);
            await db.SaveChangesAsync();

            var allAfterDelete = await db.Set<Department>().IgnoreQueryFilters().Where(d => d.Uid == uid).ToListAsync();
            Assert.Equal(2, allAfterDelete.Count);                            // 旧(关) + 当前(原地被删)
            var deletedRow = allAfterDelete.Single(d => d.ValidTo == null);
            Assert.True(deletedRow.Deleted);                                  // 当前行被标记删除
            Assert.Equal("研发中心", deletedRow.Name);                         // 内容未被改写（原地，无墓碑）
            Assert.Equal(0, await db.Set<Department>().Current().CountAsync()); // 显式 .Current() → 查不到
        }
    }

    [Fact]
    public async Task Delete_CascadesToChildTable_SameOperation()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var repo = new DepartmentRepository(db);

            var dept = new Department { Code = "D100", Name = "会务" };
            repo.Add(dept);
            var post = new Post { Code = "P100", DeptCode = "D100", Name = "主持" };
            repo.AddPost(post);
            await db.SaveChangesAsync();

            var postUid = post.Uid;
            var deptUid = dept.Uid;

            // 删除主表 -> 级联软删除子表（同一操作：原地软删除）
            repo.Delete(dept);
            await db.SaveChangesAsync();

            var posts = await db.Set<Post>().IgnoreQueryFilters().Where(p => p.Uid == postUid).ToListAsync();
            Assert.Single(posts);                            // 原地软删除：不新增版本行
            Assert.True(posts[0].Deleted);                   // 子表被软删除
            Assert.Equal(0, await db.Set<Post>().Current().CountAsync()); // 显式 .Current() → 查不到

            var depts = await db.Set<Department>().IgnoreQueryFilters().Where(d => d.Uid == deptUid).ToListAsync();
            Assert.Single(depts);
            Assert.True(depts[0].Deleted);                   // 主表被软删除
        }
    }

    [Fact]
    public async Task CopyAsNew_ResetsIdentity_And_AddRegeneratesIt()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var repo = new DepartmentRepository(db);

            var dept = new Department { Code = "D300", Name = "部" };
            repo.Add(dept);
            await db.SaveChangesAsync();

            var sourceUid = dept.Uid;
            var sourceCode = dept.Code;

            // 复制为新记录：业务字段照抄、Uid 立即换新、Code 留空待入库生成
            var copy = dept.CopyAsNew();
            Assert.NotEqual(Guid.Empty, copy.Uid);              // 新身份立即有效（不留空态）
            Assert.NotEqual(sourceUid, copy.Uid);               // 与源不同（避免同 Uid 冲突）
            Assert.Equal(string.Empty, copy.Code);              // 编码留空，由入库按实体规则生成
            Assert.Equal("部", copy.Name);                      // 业务字段照抄

            var copyUid = copy.Uid;
            repo.Add(copy);
            await db.SaveChangesAsync();

            Assert.Equal(copyUid, copy.Uid);                    // Uid 不被入库改写
            Assert.NotEqual(sourceCode, copy.Code);             // 编码已生成
            Assert.NotEqual(dept.Id, copy.Id);                  // 物理行 Id 不同
            Assert.Equal(1, await db.Set<Department>().CountAsync(d => d.Code == sourceCode));
        }
    }

    [Fact]
    public async Task Add_FillsCode_WhenEmpty()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var repo = new DepartmentRepository(db);

            var dept = new Department { Name = "无编码部门" };   // Code 留空
            repo.Add(dept);
            await db.SaveChangesAsync();

            Assert.False(string.IsNullOrEmpty(dept.Code));      // 由实体规则填充
        }
    }

    [Fact]
    public async Task User_Update_ClosesOldAndKeepsCode()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var repo = new UserRepository(db);

            var user = new User { Code = "U900", UserName = "u900", NormalizedUserName = "U900" };
            repo.Add(user);
            await db.SaveChangesAsync();

            var old = await repo.GetByCodeAsync("U900");
            Assert.NotNull(old);
            var next = old!.Copy();
            next.Nickname = "改后";
            repo.Update(old, next);
            await db.SaveChangesAsync();

            // 拉链：旧行关闭 + 新行开启（同 Code、同 Uid，Id 换代）
            Assert.Equal(2, await db.Set<User>().IgnoreQueryFilters().CountAsync(u => u.Code == "U900"));
            var current = await repo.GetByCodeAsync("U900");
            Assert.NotNull(current);
            Assert.Equal("改后", current!.Nickname);
            Assert.Equal("U900", current.Code);
            Assert.Equal(old.Uid, current.Uid);
        }
    }

    [Fact]
    public async Task ChildQuery_AfterUpdate_ReturnsSingleCurrentRow()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();
            var repo = new DepartmentRepository(db);

            var dept = new Department { Code = "D200", Name = "部" };
            repo.Add(dept);
            var post = new Post { Code = "P200", DeptCode = "D200", Name = "岗位" };
            repo.AddPost(post);
            await db.SaveChangesAsync();

            // 更新岗位（子表也走"关旧开新"）
            var oldPost = await repo.GetPostByCodeAsync("P200");
            Assert.NotNull(oldPost);
            var nextPost = oldPost!.Copy();
            nextPost.Name = "岗位2";
            repo.UpdatePost(oldPost, nextPost);
            await db.SaveChangesAsync();

            // 物理行：旧(关) + 新(开) = 2
            Assert.Equal(2, await db.Set<Post>().IgnoreQueryFilters().CountAsync(p => p.Uid == post.Uid));

            // 当前版本查询必须只有 1 条（回归点：曾漏 .Current() 会返回 2 条）
            var list = await repo.GetPostsAsync("D200");
            Assert.Single(list);
            Assert.Equal("岗位2", list[0].Name);
        }
    }
}
