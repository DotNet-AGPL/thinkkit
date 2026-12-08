using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Identity.Aggregates.RoleAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>角色菜单实体配置</summary>
public class RoleMenuConfiguration : IEntityTypeConfiguration<RoleMenu>
{
    public void Configure(EntityTypeBuilder<RoleMenu> builder)
    {
        builder.ToTable("sys_role_menu");

        builder.Property(m => m.RoleCode).HasColumnName("role_code").HasMaxLength(50);
        builder.Property(m => m.MenuCode).HasColumnName("menu_code").HasMaxLength(50);

        builder.HasIndex(m => new { m.RoleCode, m.MenuCode });
    }
}
