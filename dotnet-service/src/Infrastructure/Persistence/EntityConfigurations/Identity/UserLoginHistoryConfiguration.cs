using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Identity.Aggregates.UserAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>用户登录历史实体配置</summary>
public class UserLoginHistoryConfiguration : IEntityTypeConfiguration<UserLoginHistory>
{
    public void Configure(EntityTypeBuilder<UserLoginHistory> builder)
    {
        builder.ToTable("sys_user_login_history");

        builder.Property(h => h.UserCode).HasColumnName("user_code").HasMaxLength(50);
        builder.Property(h => h.Username).HasColumnName("username").HasMaxLength(50);
        builder.Property(h => h.TokenId).HasColumnName("token_id").HasMaxLength(100);
        builder.Property(h => h.IpAddress).HasColumnName("ip_address").HasMaxLength(50);
        builder.Property(h => h.Location).HasColumnName("location").HasMaxLength(200);
        builder.Property(h => h.Phone).HasColumnName("phone").HasMaxLength(20);
        builder.Property(h => h.Browser).HasColumnName("browser").HasMaxLength(100);
        builder.Property(h => h.BrowserVersion).HasColumnName("browser_version").HasMaxLength(50);
        builder.Property(h => h.Os).HasColumnName("os").HasMaxLength(100);
        builder.Property(h => h.OperatingSystem).HasColumnName("operating_system").HasMaxLength(200);
        builder.Property(h => h.DeviceType).HasColumnName("device_type").HasMaxLength(20);
        builder.Property(h => h.LoginStatus).HasColumnName("login_status").HasMaxLength(20);
        builder.Property(h => h.FailReason).HasColumnName("fail_reason").HasMaxLength(500);
        builder.Property(h => h.LoginTime).HasColumnName("login_time");
        builder.Property(h => h.LastAccessTime).HasColumnName("last_access_time");
        builder.Property(h => h.TokenExpireTime).HasColumnName("token_expire_time");
        builder.Property(h => h.UserAgent).HasColumnName("user_agent").HasMaxLength(500);
        builder.Property(h => h.LogoutTime).HasColumnName("logout_time");

        builder.HasIndex(h => h.UserCode);
        builder.HasIndex(h => h.TokenId);
    }
}
