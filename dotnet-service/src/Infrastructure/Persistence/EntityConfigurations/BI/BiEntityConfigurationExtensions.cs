using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.EntityConfigurations.BI;

/// <summary>BI 模块实体配置注册</summary>
internal static class BiEntityConfigurationExtensions
{
    public static ModelBuilder ApplyBiConfigurations(this ModelBuilder builder)
    {
        builder.ApplyConfiguration(new BiReportConfiguration());
        builder.ApplyConfiguration(new BiQueryHistoryConfiguration());
        return builder;
    }
}
