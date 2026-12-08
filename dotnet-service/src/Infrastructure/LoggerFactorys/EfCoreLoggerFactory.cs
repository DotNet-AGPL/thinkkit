using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.Logging;
using Serilog;
using Serilog.Extensions.Logging;
using Infrastructure.Options;

namespace Infrastructure.LoggerFactorys;

/// <summary>
/// EF Core 专用日志工厂：自持 Serilog.Sinks.File 配置，与全局 ILoggerFactory 隔离
/// </summary>
[AutoWire.Singleton]
public sealed class EfCoreLoggerFactory : IDisposable
{
    public EfCoreLoggerFactory(IConfiguration configuration)
    {
        var opt = FileLoggingOptions.Resolve(configuration, "efcore");

        Factory = new SerilogLoggerFactory(
            new LoggerConfiguration()
                .MinimumLevel.Is(opt.MinimumLevel)
                .WriteTo.ConfigureFileSink(opt)
                .CreateLogger(),
            dispose: true);
    }

    /// <summary>
    /// 仅 EF Core 使用的日志工厂
    /// </summary>
    public ILoggerFactory Factory { get; }

    public void Dispose() => Factory.Dispose();
}
