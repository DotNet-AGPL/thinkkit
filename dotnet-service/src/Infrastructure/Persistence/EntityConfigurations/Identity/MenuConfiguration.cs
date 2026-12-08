using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Identity.Aggregates.MenuAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>菜单实体配置</summary>
public class MenuConfiguration : IEntityTypeConfiguration<Menu>
{
    public void Configure(EntityTypeBuilder<Menu> builder)
    {
        builder.ToTable("sys_menus");

        builder.Property(m => m.Name).HasColumnName("name").HasMaxLength(100);
        builder.Property(m => m.Description).HasColumnName("description").HasMaxLength(500);
        builder.Property(m => m.ParentCode).HasColumnName("parent_code").HasMaxLength(50);
        builder.Property(m => m.Ancestors).HasColumnName("ancestors").HasMaxLength(500);
        builder.Property(m => m.MenuType).HasColumnName("menu_type").HasMaxLength(20);
        builder.Property(m => m.Sort).HasColumnName("sort");
        builder.Property(m => m.Path).HasColumnName("path").HasMaxLength(200);
        builder.Property(m => m.Status).HasColumnName("status");
        builder.Property(m => m.Icon).HasColumnName("icon").HasMaxLength(100);
        builder.Property(m => m.Permission).HasColumnName("permission").HasMaxLength(200);

        builder.HasIndex(m => m.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
        builder.HasIndex(m => m.ParentCode);
    }
}
