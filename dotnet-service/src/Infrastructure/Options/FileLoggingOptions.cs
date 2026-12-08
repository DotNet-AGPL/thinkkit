using Microsoft.Extensions.Configuration;
using Serilog.Events;

namespace Infrastructure.Options;

/// <summary>文件日志目标配置（FileLogging 扁平数组，按 Name 取用）</summary>
public sealed class FileLoggingOptions
{
    /// <summary>配置节名称</summary>
    public const string SectionName = "FileLogging";

    /// <summary>目标名称</summary>
    public string Name { get; set; } = string.Empty;

    /// <summary>日志目录（相对启动目录或绝对路径）</summary>
    public string Directory { get; set; } = "app_data/logs";

    /// <summary>文件名（按天滚动占位，如 server-.log）</summary>
    public string FileName { get; set; } = string.Empty;

    /// <summary>最低记录级别</summary>
    public LogEventLevel MinimumLevel { get; set; } = LogEventLevel.Information;

    /// <summary>单文件大小上限（字节）；达到上限后滚动出新文件，同一天允许多个文件；&lt;=0 表示不按大小滚动</summary>
    public long FileSizeLimitBytes { get; set; } = 32L * 1024 * 1024;

    /// <summary>是否允许单文件达到上限后滚动出新文件</summary>
    public bool RollOnFileSizeLimit { get; set; } = true;

    /// <summary>保留的日志文件数量上限（含同一天的多个文件）；&lt;=0 表示不限制</summary>
    public int RetainedFileCount { get; set; } = 200;

    /// <summary>日志文件保留天数；&lt;=0 表示不按时间清理</summary>
    public int RetainedFileTimeLimitDays { get; set; } = 14;

    /// <summary>解析为绝对路径：相对路径基于启动目录（AppContext.BaseDirectory），绝对路径原样返回</summary>
    public string ResolveDirectory()
    {
        if (string.IsNullOrWhiteSpace(Directory))
            return Path.Combine(AppContext.BaseDirectory, "app_data", "logs");

        return Path.IsPathRooted(Directory)
            ? Directory
            : Path.Combine(AppContext.BaseDirectory, Directory);
    }

    /// <summary>从 FileLogging 扁平数组按 Name 取目标（不存在则用缺省兜底）</summary>
    public static FileLoggingOptions Resolve(IConfiguration configuration, string name)
    {
        // 直接用类绑定整个数组（Microsoft.Extensions.Configuration.Binder）
        var list = configuration.GetSection(SectionName).Get<List<FileLoggingOptions>>() ?? new();
        var opt = list.FirstOrDefault(x => string.Equals(x.Name, name, StringComparison.OrdinalIgnoreCase));
        return opt ?? new FileLoggingOptions { Name = name, FileName = $"{name}-.log" };
    }
}
