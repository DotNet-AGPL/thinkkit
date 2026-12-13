using Domain.Data;
using Domain.Permission.Aggregates.EntityMetaAggregate;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Repositories.Data;
using Infrastructure.Security;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;

namespace Infrastructure.Extensions;

public static class InfrastructureServiceCollectionExtensions
{
    /// <summary>
    /// 注册服务
    /// </summary>
    public static IServiceCollection AddInfrastructureServices(this IServiceCollection services)
    {
        // AutoWire服务注册
        services.AddInfrastructureAutoWireServices();

        // 数据管理：按运行时数据库提供程序二选一（AutoWire 只能一对一注册，不能按 provider 分派）。
        // 显式 new：零反射（AOT/裁剪友好），构造器变更编译期就能发现。
        services.AddScoped<IDbIntrospector>(sp =>
        {
            var dbContext = sp.GetRequiredService<AppDbContext>();
            var entityMetaRepository = sp.GetRequiredService<IEntityMetaRepository>();
            return dbContext.Database.IsNpgsql()
                ? new PostgresDbIntrospector(dbContext, entityMetaRepository)
                : new SqliteDbIntrospector(dbContext, entityMetaRepository);
        });
        services.AddScoped<IDataBackupStrategy>(sp =>
        {
            var dbContext = sp.GetRequiredService<AppDbContext>();
            return dbContext.Database.IsNpgsql()
                ? new PostgresSnapshotBackup(dbContext)
                : new SqliteVacuumBackup(dbContext);
        });

        // 用户功能权限缓存（Domain 解析 + 60s 缓存）；接口映射到同一实例，保证 InvalidateAll 生效
        services.AddMemoryCache();
        services.AddSingleton<UserPermissionCache>();
        services.AddSingleton<Shared.Authorization.IUserPermissionProvider>(
            sp => sp.GetRequiredService<UserPermissionCache>());

        return services;
    }
}
