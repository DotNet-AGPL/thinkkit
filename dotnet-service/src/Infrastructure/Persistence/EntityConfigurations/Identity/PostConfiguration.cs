using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Identity.Aggregates.DepartmentAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>岗位实体配置</summary>
public class PostConfiguration : IEntityTypeConfiguration<Post>
{
    public void Configure(EntityTypeBuilder<Post> builder)
    {
        builder.ToTable("sys_post");

        builder.Property(p => p.DeptCode).HasColumnName("dept_code").HasMaxLength(50);
        builder.Property(p => p.Name).HasColumnName("name").HasMaxLength(100);
        builder.Property(p => p.Category).HasColumnName("category").HasMaxLength(50);
        builder.Property(p => p.Level).HasColumnName("level").HasMaxLength(20);
        builder.Property(p => p.Sort).HasColumnName("sort");
        builder.Property(p => p.Status).HasColumnName("status").HasMaxLength(20);

        builder.HasIndex(p => p.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
        builder.HasIndex(p => p.DeptCode);
    }
}
