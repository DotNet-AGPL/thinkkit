using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Identity.Aggregates.RoleAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>角色实体配置</summary>
public class RoleConfiguration : IEntityTypeConfiguration<Role>
{
    public void Configure(EntityTypeBuilder<Role> builder)
    {
        builder.ToTable("sys_role");

        builder.Property(r => r.Name).HasColumnName("name").HasMaxLength(100);
        builder.Property(r => r.Description).HasColumnName("description").HasMaxLength(500);
        builder.Property(r => r.Status).HasColumnName("status");
        builder.Property(r => r.Sort).HasColumnName("sort");
        builder.Property(r => r.HomeMenuCode).HasColumnName("home_menu_code").HasMaxLength(50);

        builder.HasIndex(r => r.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
    }
}
