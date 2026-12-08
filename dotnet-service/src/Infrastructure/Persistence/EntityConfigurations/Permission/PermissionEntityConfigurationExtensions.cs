using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.EntityConfigurations.Permission;

/// <summary>实体元数据模块实体配置注册</summary>
internal static class PermissionEntityConfigurationExtensions
{
    public static ModelBuilder ApplyPermissionConfigurations(this ModelBuilder builder)
    {
        builder.ApplyConfiguration(new EntityMetaConfiguration());
        return builder;
    }
}
