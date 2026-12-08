using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.EntityConfigurations.Identity;

/// <summary>身份权限模块实体配置注册</summary>
internal static class IdentityEntityConfigurationExtensions
{
    public static ModelBuilder ApplyIdentityConfigurations(this ModelBuilder builder)
    {
        builder.ApplyConfiguration(new DepartmentConfiguration());
        builder.ApplyConfiguration(new MenuConfiguration());
        builder.ApplyConfiguration(new PostConfiguration());
        builder.ApplyConfiguration(new RoleConfiguration());
        builder.ApplyConfiguration(new RoleMemberConfiguration());
        builder.ApplyConfiguration(new RoleMenuConfiguration());
        builder.ApplyConfiguration(new UserConfiguration());
        builder.ApplyConfiguration(new UserDepartmentConfiguration());
        builder.ApplyConfiguration(new UserLoginHistoryConfiguration());
        return builder;
    }
}
