using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.EntityConfigurations.Data;

/// <summary>数据管理模块实体配置注册</summary>
internal static class DataEntityConfigurationExtensions
{
    public static ModelBuilder ApplyDataConfigurations(this ModelBuilder builder)
    {
        builder.ApplyConfiguration(new DataQueryLogConfiguration());
        return builder;
    }
}
