using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Interceptors;
using Infrastructure.Options;

namespace Infrastructure.Persistence.Extensions;

/// <summary>
/// AppDbContext 注册：数据库提供程序选择、SQLite 相对路径解析、拦截器、EF 专用日志
/// </summary>
internal static class DbContextExtensions
{
    internal static IServiceCollection AddAppDbContext(this IServiceCollection services, IConfiguration configuration)
    {
        var dbOptions = configuration.GetSection(DatabaseOptions.SectionName).Get<DatabaseOptions>() ?? new DatabaseOptions();
        var dbProvider = dbOptions.Provider;
        var connStr = configuration.GetConnectionString(dbProvider)!;

        // SQLite 相对路径基于启动目录解析（消除对 CWD 的依赖），并确保目录存在
        if (dbProvider == "SQLite")
        {
            var csb = new SqliteConnectionStringBuilder(connStr);
            if (!string.IsNullOrEmpty(csb.DataSource) && !Path.IsPathRooted(csb.DataSource))
            {
                csb.DataSource = Path.Combine(AppContext.BaseDirectory, csb.DataSource);
                connStr = csb.ConnectionString;
                var dir = Path.GetDirectoryName(csb.DataSource);
                if (!string.IsNullOrEmpty(dir)) Directory.CreateDirectory(dir);
            }
        }

        services.AddDbContext<AppDbContext>((sp, options) =>
        {
            options.AddInterceptors(sp.GetRequiredService<AutoFillSaveChangesInterceptor>());
            options.AddInterceptors(sp.GetRequiredService<SaveChangesOperationLogInterceptor>());

            // EF Core 仅使用 Serilog 文件日志，脱离应用默认日志 provider
            options.UseLoggerFactory(sp.GetRequiredService<Infrastructure.LoggerFactorys.EfCoreLoggerFactory>().Factory);

            switch (dbProvider)
            {
                case "SQLite":
                    options.UseSqlite(connStr);
                    break;
                case "Postgres":
                    options.UseNpgsql(connStr);
                    break;
                default:
                    throw new InvalidOperationException($"不支持的数据库提供程序: {dbProvider}");
            }
        }, ServiceLifetime.Scoped);

        return services;
    }
}
