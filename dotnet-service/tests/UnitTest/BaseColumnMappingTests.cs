using Domain.Common;
using Infrastructure.Persistence;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;

namespace UnitTest;

/// <summary>
/// 基类列映射契约：code / create_time / update_time / deleted /
/// create_by_code / update_by_code / remark 统一由 AppDbContext 集中映射，
/// 各 EntityConfiguration 不应再重复声明。
/// </summary>
public class BaseColumnMappingTests
{
    private static readonly Dictionary<string, (string Column, int? MaxLength)> Expected = new()
    {
        ["Code"] = ("code", 50),
        ["CreateTime"] = ("create_time", null),
        ["UpdateTime"] = ("update_time", null),
        ["Deleted"] = ("deleted", null),
        ["CreateByCode"] = ("create_by_code", 50),
        ["UpdateByCode"] = ("update_by_code", 50),
        ["Remark"] = ("remark", 500),
    };

    private static AppDbContext CreateContext(out SqliteConnection connection)
    {
        connection = new SqliteConnection("DataSource=:memory:");
        connection.Open();
        var options = new DbContextOptionsBuilder<AppDbContext>().UseSqlite(connection).Options;
        return new AppDbContext(options);
    }

    [Fact]
    public void AllEntities_ShouldMapStandardColumns()
    {
        using var ctx = CreateContext(out var conn);
        using (conn)
        {
            var entities = ctx.Model.GetEntityTypes()
                .Where(t => typeof(IBaseEntity).IsAssignableFrom(t.ClrType))
                .ToList();

            Assert.NotEmpty(entities);

            foreach (var entity in entities)
            {
                var hasRemark = typeof(BaseEntity).IsAssignableFrom(entity.ClrType);
                foreach (var (property, expected) in Expected)
                {
                    if (property == "Remark" && !hasRemark)
                        continue;   // User 继承 IdentityUser，无 Remark

                    var prop = entity.FindProperty(property);
                    Assert.NotNull(prop);
                    Assert.Equal(expected.Column, prop!.GetColumnName());
                    if (expected.MaxLength is not null)
                        Assert.Equal(expected.MaxLength, prop.GetMaxLength());
                }
            }
        }
    }

    [Fact]
    public void EnsureCreated_ShouldGenerateSnakeCaseBaseColumns()
    {
        using var ctx = CreateContext(out var conn);
        using (conn)
        {
            ctx.Database.EnsureCreated();

            var noticeColumns = ReadColumns(conn, "sys_notice");
            Assert.Contains("code", noticeColumns);
            Assert.Contains("create_time", noticeColumns);
            Assert.Contains("update_time", noticeColumns);
            Assert.Contains("deleted", noticeColumns);
            Assert.Contains("create_by_code", noticeColumns);
            Assert.Contains("update_by_code", noticeColumns);
            Assert.Contains("remark", noticeColumns);
            Assert.DoesNotContain("Code", noticeColumns);
            Assert.DoesNotContain("Remark", noticeColumns);

            // User 继承 IdentityUser，仅有自有的 remarks 列
            var userColumns = ReadColumns(conn, "sys_user");
            Assert.Contains("remarks", userColumns);
            Assert.DoesNotContain("remark", userColumns);
            Assert.Contains("create_by_code", userColumns);
        }
    }

    private static HashSet<string> ReadColumns(SqliteConnection connection, string table)
    {
        var columns = new HashSet<string>(StringComparer.Ordinal);
        using var cmd = connection.CreateCommand();
        cmd.CommandText = $"SELECT name FROM pragma_table_info('{table}')";
        using var reader = cmd.ExecuteReader();
        while (reader.Read())
            columns.Add(reader.GetString(0));
        return columns;
    }
}
