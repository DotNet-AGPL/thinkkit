using Domain.Identity.Aggregates.UserAggregate;
using Infrastructure.Persistence.EntityConfigurations.Audit;
using Infrastructure.Persistence.EntityConfigurations.Ai;
using Infrastructure.Persistence.EntityConfigurations.BI;
using Infrastructure.Persistence.EntityConfigurations.Data;
using Infrastructure.Persistence.EntityConfigurations.Identity;
using Infrastructure.Persistence.EntityConfigurations.Notice;
using Infrastructure.Persistence.EntityConfigurations.Permission;
using Infrastructure.Persistence.EntityConfigurations.Storage;
using Microsoft.AspNetCore.Identity;
using Microsoft.AspNetCore.Identity.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence;

/// <summary>应用数据库上下文</summary>
public class AppDbContext : IdentityDbContext<User, IdentityRole<long>, long>
{
    public AppDbContext(DbContextOptions<AppDbContext> options) : base(options)
    {
    }

    protected override void OnModelCreating(ModelBuilder builder)
    {
        base.OnModelCreating(builder);

        // 显式注册实体配置（按模块拆分，避免程序集扫描）
        // 新增实体配置时，在对应模块的 XxxEntityConfigurationExtensions 中登记。
        builder
            .ApplyAuditConfigurations()
            .ApplyAiConfigurations()
            .ApplyBiConfigurations()
            .ApplyDataConfigurations()
            .ApplyIdentityConfigurations()
            .ApplyNoticeConfigurations()
            .ApplyPermissionConfigurations()
            .ApplyStorageConfigurations();

        // 拉链（版本化）：列映射 + "每实体一个当前行"的部分唯一索引（valid_to IS NULL）
        foreach (var entityType in builder.Model.GetEntityTypes())
        {
            var clrType = entityType.ClrType;
            var isBaseEntity = typeof(Domain.Common.BaseEntity).IsAssignableFrom(clrType);
            var isUser = clrType == typeof(User);
            // 注意：User 继承 IdentityUser 且仅实现 IBaseEntity（无 Remark），故按接口判断
            var isBaseAware = typeof(Domain.Common.IBaseEntity).IsAssignableFrom(clrType);
            if (!isBaseAware)
                continue;

            var entityBuilder = builder.Entity(clrType);

            // 基类列：统一映射（各 EntityConfiguration 不再重复写 code/create_time/.../remark）
            entityBuilder.Property(nameof(Domain.Common.IBaseEntity.Code)).HasColumnName("code").HasMaxLength(50);
            entityBuilder.Property(nameof(Domain.Common.IBaseEntity.CreateTime)).HasColumnName("create_time");
            entityBuilder.Property(nameof(Domain.Common.IBaseEntity.UpdateTime)).HasColumnName("update_time");
            entityBuilder.Property(nameof(Domain.Common.IBaseEntity.Deleted)).HasColumnName("deleted");
            entityBuilder.Property(nameof(Domain.Common.IBaseEntity.CreateByCode)).HasColumnName("create_by_code").HasMaxLength(50);
            entityBuilder.Property(nameof(Domain.Common.IBaseEntity.UpdateByCode)).HasColumnName("update_by_code").HasMaxLength(50);
            if (isBaseEntity)
            {
                entityBuilder.Property(nameof(Domain.Common.BaseEntity.Remark)).HasColumnName("remark").HasMaxLength(500);
            }

            entityBuilder.Property(nameof(Domain.Common.IBaseEntity.Uid)).HasColumnName("uid");
            entityBuilder.Property(nameof(Domain.Common.IBaseEntity.ValidFrom)).HasColumnName("valid_from");
            entityBuilder.Property(nameof(Domain.Common.IBaseEntity.ValidTo)).HasColumnName("valid_to");
            entityBuilder.HasIndex(nameof(Domain.Common.IBaseEntity.Uid))
                .IsUnique()
                .HasFilter("valid_to IS NULL")
                .HasDatabaseName($"ux_{entityType.GetTableName()}_uid_open");

            // 单据实体：统一映射 bill_status 列 + 普通索引（子类 EntityConfiguration 不再重复写）
            if (typeof(Domain.Common.BillEntity).IsAssignableFrom(clrType))
            {
                entityBuilder.Property(nameof(Domain.Common.BillEntity.BillStatus))
                    .HasColumnName("bill_status")
                    .HasMaxLength(20)
                    .HasConversion<string>()
                    .IsRequired();
                entityBuilder.HasIndex(nameof(Domain.Common.BillEntity.BillStatus))
                    .HasDatabaseName($"ix_{entityType.GetTableName()}_bill_status");
            }

            // Identity 默认的 UserNameIndex（唯一）随版本化改部分唯一
            if (isUser)
            {
                entityBuilder.HasIndex(nameof(IdentityUser<long>.NormalizedUserName))
                    .IsUnique()
                    .HasDatabaseName("UserNameIndex")
                    .HasFilter("valid_to IS NULL AND deleted = 0");
            }
        }

        // 部分唯一索引过滤器里的 "deleted = 0" 是 SQLite 写法；PostgreSQL 的 deleted 是 BOOLEAN，
        // 需要改成 "deleted = FALSE"，否则 PG 上 EnsureCreated 会报 boolean = integer。
        // 各 EntityConfiguration 仍按 SQLite 习惯写 deleted = 0，这里按当前 provider 统一改写。
        var falseLiteral = Database.IsNpgsql() ? "FALSE" : "0";
        if (falseLiteral != "0")
        {
            foreach (var entityType in builder.Model.GetEntityTypes())
            {
                foreach (var index in entityType.GetIndexes())
                {
                    var filter = index.GetFilter();
                    if (!string.IsNullOrEmpty(filter)
                        && filter.Contains("deleted = 0", StringComparison.OrdinalIgnoreCase))
                    {
                        index.SetFilter(filter.Replace(
                            "deleted = 0",
                            "deleted = " + falseLiteral,
                            StringComparison.OrdinalIgnoreCase));
                    }
                }
            }
        }
    }
}
