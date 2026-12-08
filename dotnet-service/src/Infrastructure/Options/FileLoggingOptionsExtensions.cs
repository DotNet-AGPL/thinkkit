using Serilog;
using Serilog.Configuration;

namespace Infrastructure.Options;

/// <summary>文件日志落盘统一配置：按天 + 按文件大小滚动（同一天可产生多个文件）</summary>
public static class FileLoggingOptionsExtensions
{
    /// <summary>默认输出模板</summary>
    public const string DefaultOutputTemplate =
        "{Timestamp:yyyy-MM-dd HH:mm:ss.fff} [{Level:u3}] {SourceContext} {Message:lj}{NewLine}{Exception}";

    /// <summary>按配置装配 Serilog 文件 sink</summary>
    public static LoggerConfiguration ConfigureFileSink(
        this LoggerSinkConfiguration sinkConfiguration,
        FileLoggingOptions options,
        string outputTemplate = DefaultOutputTemplate)
    {
        ArgumentNullException.ThrowIfNull(sinkConfiguration);
        ArgumentNullException.ThrowIfNull(options);

        var logDirectory = options.ResolveDirectory();
        System.IO.Directory.CreateDirectory(logDirectory);

        var fileSizeLimitBytes = options.FileSizeLimitBytes > 0 ? options.FileSizeLimitBytes : (long?)null;
        var rollOnFileSizeLimit = fileSizeLimitBytes.HasValue && options.RollOnFileSizeLimit;
        var retainedFileCountLimit = options.RetainedFileCount > 0 ? options.RetainedFileCount : (int?)null;
        var retainedFileTimeLimit = options.RetainedFileTimeLimitDays > 0
            ? TimeSpan.FromDays(options.RetainedFileTimeLimitDays)
            : (TimeSpan?)null;

        return sinkConfiguration.File(
            Path.Combine(logDirectory, options.FileName),
            rollingInterval: RollingInterval.Day,
            fileSizeLimitBytes: fileSizeLimitBytes,
            rollOnFileSizeLimit: rollOnFileSizeLimit,
            retainedFileCountLimit: retainedFileCountLimit,
            retainedFileTimeLimit: retainedFileTimeLimit,
            shared: true,
            outputTemplate: outputTemplate);
    }
}
