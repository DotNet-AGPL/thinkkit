using Application.Audit.LoginHistory.Vo;
using Application.Notice.Notice.Vo;
using Application.Storage.BusinessFile.Vo;
using Application.Storage.PersonalFile.Vo;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.Extensions.DependencyInjection;
using Infrastructure.Persistence;
using BusinessFileEntity = Domain.Storage.Aggregates.BusinessFileAggregate.BusinessFile;
using NoticeEntity = Domain.Notice.Aggregates.NoticeAggregate.Notice;
using PersonalFileEntity = Domain.Storage.Aggregates.PersonalFileAggregate.PersonalFile;
using UserLoginHistoryEntity = Domain.Identity.Aggregates.UserAggregate.UserLoginHistory;

namespace UnitTest;

/// <summary>
/// 内嵌 Mapperly 列表投影（<c>PageVo.Project</c>）验证：
/// ① 生成的投影能被 EF 翻译成 SQL（在 SQLite 上真实执行）；② 字段一一对齐（含 BaseEntity 的 Id/Code/CreateTime）。
/// </summary>
public class VoProjectionTests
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
    public async Task PersonalFile_PageVo_Project_Translatable_And_FieldAligned()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();

            db.Set<PersonalFileEntity>().Add(new PersonalFileEntity
            {
                Code = "PF1",
                FileData = "{\"f\":1}",
                Remark = "个人文件"
            });
            await db.SaveChangesAsync();

            var rows = await PersonalFileManageVo.PageVo
                .Project(db.Set<PersonalFileEntity>().OrderByDescending(x => x.CreateTime))
                .ToListAsync();

            var row = Assert.Single(rows);
            Assert.True(row.Id > 0);
            Assert.Equal("PF1", row.Code);
            Assert.Equal("{\"f\":1}", row.FileData);
            Assert.Equal("个人文件", row.Remark);
        }
    }

    [Fact]
    public async Task BusinessFile_PageVo_Project_Translatable_And_FieldAligned()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();

            db.Set<BusinessFileEntity>().Add(new BusinessFileEntity
            {
                Code = "BF1",
                FileData = "{\"b\":1}",
                Remark = "业务文件"
            });
            await db.SaveChangesAsync();

            var rows = await BusinessFileManageVo.PageVo
                .Project(db.Set<BusinessFileEntity>().OrderByDescending(x => x.CreateTime))
                .ToListAsync();

            var row = Assert.Single(rows);
            Assert.True(row.Id > 0);
            Assert.Equal("BF1", row.Code);
            Assert.Equal("{\"b\":1}", row.FileData);
            Assert.Equal("业务文件", row.Remark);
        }
    }

    [Fact]
    public async Task Notice_PageVo_Project_Translatable_And_Enum_To_Name()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();

            db.Set<NoticeEntity>().Add(new NoticeEntity
            {
                Code = "N1",
                Title = "停服通知",
                Content = "内容",
                NoticeType = NoticeEntity.NoticeTypeEnum.URGENT,
                Level = NoticeEntity.LevelEnum.IMPORTANT,
                IsTop = true,
                Sort = 3,
                Status = true,
                PublishTime = new DateTime(2026, 10, 1)
            });
            await db.SaveChangesAsync();

            var rows = await NoticeManageVo.PageVo
                .Project(db.Set<NoticeEntity>().OrderByDescending(x => x.IsTop).ThenBy(x => x.Sort))
                .ToListAsync();

            var row = Assert.Single(rows);
            Assert.True(row.Id > 0);
            Assert.Equal("N1", row.Code);
            Assert.Equal("停服通知", row.Title);
            Assert.Equal("URGENT", row.NoticeType);   // 枚举 → 名称字符串（非数字）
            Assert.Equal("IMPORTANT", row.Level);
            Assert.True(row.IsTop);
            Assert.Equal(3, row.Sort);
        }
    }

    [Fact]
    public async Task NoticePortalVo_Project_Translatable_And_Enum_To_Name()
    {
        var (provider, conn) = Build();
        using (provider)
        using (conn)
        {
            using var scope = provider.CreateScope();
            var db = scope.ServiceProvider.GetRequiredService<AppDbContext>();

            db.Set<NoticeEntity>().Add(new NoticeEntity
            {
                Code = "N2",
                Title = "门户公告",
                Content = "门户内容",
                NoticeType = NoticeEntity.NoticeTypeEnum.MAINTENANCE,
                Level = NoticeEntity.LevelEnum.NORMAL,
                IsTop = false,
                PublishTime = new DateTime(2026, 10, 2)
            });
            await db.SaveChangesAsync();

            var rows = await NoticePortalVo
                .Project(db.Set<NoticeEntity>().OrderByDescending(x => x.PublishTime))
                .ToListAsync();

            var row = Assert.Single(rows);
            Assert.Equal("门户公告", row.Title);
            Assert.Equal("门户内容", row.Content);
            Assert.Equal("MAINTENANCE", row.NoticeType);
            Assert.Equal("NORMAL", row.Level);
        }
    }

    [Fact]
    public void Notice_DetailVo_From_Enum_To_Name()
    {
        var vo = NoticeManageVo.DetailVo.From(new NoticeEntity
        {
            Code = "N3",
            Title = "详情",
            Content = "详情内容",
            NoticeType = NoticeEntity.NoticeTypeEnum.ANNOUNCEMENT,
            Level = NoticeEntity.LevelEnum.IMPORTANT
        });

        Assert.Equal("N3", vo.Code);
        Assert.Equal("详情内容", vo.Content);
        Assert.Equal("ANNOUNCEMENT", vo.NoticeType);
        Assert.Equal("IMPORTANT", vo.Level);
    }

    [Fact]
    public void File_DetailVo_From_FieldAligned()
    {
        var pf = PersonalFileManageVo.DetailVo.From(new PersonalFileEntity
        {
            Id = 7,
            Code = "PF9",
            FileData = "{\"a\":1}",
            Remark = "个人",
            CreateTime = new DateTime(2026, 10, 3)
        });
        Assert.Equal(7, pf.Id);
        Assert.Equal("PF9", pf.Code);
        Assert.Equal("{\"a\":1}", pf.FileData);
        Assert.Equal("个人", pf.Remark);
        Assert.Equal(new DateTime(2026, 10, 3), pf.CreateTime);

        var bf = BusinessFileManageVo.DetailVo.From(new BusinessFileEntity
        {
            Id = 8,
            Code = "BF9",
            FileData = "{\"b\":2}",
            Remark = "业务"
        });
        Assert.Equal(8, bf.Id);
        Assert.Equal("BF9", bf.Code);
        Assert.Equal("{\"b\":2}", bf.FileData);
        Assert.Equal("业务", bf.Remark);
    }

    [Fact]
    public void LoginHistory_LogVo_From_Renames_Enum_And_ExtraParam()
    {
        var vo = LoginHistoryManageVo.LogVo.From(new UserLoginHistoryEntity
        {
            Id = 11,
            UserCode = "U22",
            Username = "bob",
            IpAddress = "192.168.1.9",
            Location = "北京",
            DeviceType = UserLoginHistoryEntity.DeviceTypeEnum.PC,
            LoginStatus = UserLoginHistoryEntity.LoginStatusEnum.SUCCESS,
            LogoutTime = new DateTime(2026, 10, 4, 10, 0, 0)
        }, 42);

        Assert.Equal(11, vo.Id);
        Assert.Equal("U22", vo.UserCode);
        Assert.Equal("bob", vo.Username);
        Assert.Equal("192.168.1.9", vo.LoginIp);     // 重命名：IpAddress → LoginIp
        Assert.Equal("北京", vo.LoginLocation);       // 重命名：Location → LoginLocation
        Assert.Equal("PC", vo.DeviceType);           // 枚举 → 名称
        Assert.Equal("SUCCESS", vo.LoginStatus);
        Assert.Equal(42, vo.OnlineDuration);         // 额外参数按名映射
    }
}
