using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Identity.Aggregates.RoleAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>角色成员实体配置</summary>
public class RoleMemberConfiguration : IEntityTypeConfiguration<RoleMember>
{
    public void Configure(EntityTypeBuilder<RoleMember> builder)
    {
        builder.ToTable("sys_role_member");

        builder.Property(m => m.RoleCode).HasColumnName("role_code").HasMaxLength(50);
        builder.Property(m => m.MemberCode).HasColumnName("member_code").HasMaxLength(50);
        builder.Property(m => m.MemberType).HasColumnName("member_type").HasMaxLength(20);

        builder.HasIndex(m => new { m.RoleCode, m.MemberCode, m.MemberType });
    }
}
