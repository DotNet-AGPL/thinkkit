using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Identity.Aggregates.DepartmentAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>部门实体配置</summary>
public class DepartmentConfiguration : IEntityTypeConfiguration<Department>
{
    public void Configure(EntityTypeBuilder<Department> builder)
    {
        builder.ToTable("sys_department");

        builder.Property(d => d.Name).HasColumnName("name").HasMaxLength(100);
        builder.Property(d => d.ParentCode).HasColumnName("parent_code").HasMaxLength(50);
        builder.Property(d => d.Ancestors).HasColumnName("ancestors").HasMaxLength(500);
        builder.Property(d => d.IsMasterOrg).HasColumnName("is_master_org");
        builder.Property(d => d.OrgType).HasColumnName("org_type").HasMaxLength(20);
        builder.Property(d => d.LeaderCode).HasColumnName("leader_code").HasMaxLength(50);
        builder.Property(d => d.LeaderName).HasColumnName("leader_name").HasMaxLength(50);
        builder.Property(d => d.Phone).HasColumnName("phone").HasMaxLength(20);
        builder.Property(d => d.Email).HasColumnName("email").HasMaxLength(100);
        builder.Property(d => d.Address).HasColumnName("address").HasMaxLength(500);
        builder.Property(d => d.Status).HasColumnName("status").HasMaxLength(20);
        builder.Property(d => d.Sort).HasColumnName("sort");

        builder.HasIndex(d => d.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
        builder.HasIndex(d => d.ParentCode);
    }
}
