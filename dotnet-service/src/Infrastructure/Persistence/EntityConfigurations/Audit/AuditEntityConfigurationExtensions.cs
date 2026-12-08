using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.EntityConfigurations.Audit;

/// <summary>审计模块实体配置注册</summary>
internal static class AuditEntityConfigurationExtensions
{
    public static ModelBuilder ApplyAuditConfigurations(this ModelBuilder builder)
    {
        builder.ApplyConfiguration(new OperationConfigConfiguration());
        builder.ApplyConfiguration(new OperationLogConfiguration());
        builder.ApplyConfiguration(new OperationLogDetailConfiguration());
        return builder;
    }
}
