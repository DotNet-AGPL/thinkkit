using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Identity.Aggregates.UserAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>用户部门关联实体配置</summary>
public class UserDepartmentConfiguration : IEntityTypeConfiguration<UserDepartment>
{
    public void Configure(EntityTypeBuilder<UserDepartment> builder)
    {
        builder.ToTable("sys_user_department");

        builder.Property(ud => ud.UserCode).HasColumnName("user_code").HasMaxLength(50);
        builder.Property(ud => ud.DeptCode).HasColumnName("dept_code").HasMaxLength(50);
        builder.Property(ud => ud.OrgCode).HasColumnName("org_code").HasMaxLength(50);
        builder.Property(ud => ud.PostCode).HasColumnName("post_code").HasMaxLength(50);
        builder.Property(ud => ud.IsMain).HasColumnName("is_main");
        builder.Property(ud => ud.PostName).HasColumnName("post_name").HasMaxLength(100);
        builder.Property(ud => ud.DirectSuperiorCode).HasColumnName("direct_superior_code").HasMaxLength(50);
        builder.Property(ud => ud.Sort).HasColumnName("sort");

        builder.HasIndex(ud => new { ud.UserCode, ud.DeptCode });
    }
}
