using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.EntityConfigurations.Storage;

/// <summary>存储模块实体配置注册</summary>
internal static class StorageEntityConfigurationExtensions
{
    public static ModelBuilder ApplyStorageConfigurations(this ModelBuilder builder)
    {
        builder.ApplyConfiguration(new BusinessFileConfiguration());
        builder.ApplyConfiguration(new PersonalFileConfiguration());
        builder.ApplyConfiguration(new SysFileConfiguration());
        return builder;
    }
}
