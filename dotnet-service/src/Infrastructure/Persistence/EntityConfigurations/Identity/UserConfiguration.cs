using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Identity.Aggregates.UserAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>用户实体配置</summary>
public class UserConfiguration : IEntityTypeConfiguration<User>
{
    public void Configure(EntityTypeBuilder<User> builder)
    {
        builder.ToTable("sys_user");

        builder.Property(u => u.Nickname).HasColumnName("nickname").HasMaxLength(50);
        builder.Property(u => u.Gender).HasColumnName("gender").HasMaxLength(20);
        builder.Property(u => u.LastLoginTime).HasColumnName("last_login_time");
        builder.Property(u => u.LastLoginIp).HasColumnName("last_login_ip").HasMaxLength(50);
        builder.Property(u => u.Status).HasColumnName("status").HasMaxLength(20);
        builder.Property(u => u.IsAdmin).HasColumnName("is_admin");
        builder.Property(u => u.IsInitPwd).HasColumnName("is_init_pwd");
        builder.Property(u => u.Remarks).HasColumnName("remarks").HasMaxLength(500);

        builder.HasIndex(u => u.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
        builder.HasIndex(u => u.UserName).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
    }
}
