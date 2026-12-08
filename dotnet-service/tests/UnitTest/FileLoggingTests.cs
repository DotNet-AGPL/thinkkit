using Infrastructure.Options;
using Serilog;
using Serilog.Events;

namespace UnitTest;

/// <summary>文件日志落盘策略：生产仅 Error，且按天 + 按大小滚动（同一天允许多个文件）</summary>
public sealed class FileLoggingTests : IDisposable
{
    private readonly string _directory = Path.Combine(
        Path.GetTempPath(),
        "opencode",
        "file-logging-tests",
        Guid.NewGuid().ToString("N"));

    [Fact]
    public void ConfigureFileSink_WithErrorMinimum_WritesOnlyErrors()
    {
        var options = CreateOptions(minimumLevel: LogEventLevel.Error);
        WriteLogs(options, logger =>
        {
            logger.Information("info-should-not-be-persisted");
            logger.Warning("warning-should-not-be-persisted");
            logger.Error("error-should-be-persisted");
        });

        var content = ReadAllLogs();
        Assert.Contains("error-should-be-persisted", content);
        Assert.DoesNotContain("info-should-not-be-persisted", content);
        Assert.DoesNotContain("warning-should-not-be-persisted", content);
    }

    [Fact]
    public void ConfigureFileSink_WithWarningMinimum_KeepsWarningsAndErrors()
    {
        var options = CreateOptions(minimumLevel: LogEventLevel.Warning);
        WriteLogs(options, logger =>
        {
            logger.Information("info-should-not-be-persisted");
            logger.Warning("warning-should-be-persisted");
            logger.Error("error-should-be-persisted");
        });

        var content = ReadAllLogs();
        Assert.Contains("warning-should-be-persisted", content);
        Assert.Contains("error-should-be-persisted", content);
        Assert.DoesNotContain("info-should-not-be-persisted", content);
    }

    [Fact]
    public void ConfigureFileSink_WithSizeLimit_RollsMultipleFilesWithinSameDay()
    {
        var options = CreateOptions(
            minimumLevel: LogEventLevel.Information,
            fileSizeLimitBytes: 2048,
            rollOnFileSizeLimit: true);

        WriteLogs(options, logger =>
        {
            for (var i = 0; i < 200; i++)
            {
                logger.Information("rolling-line-{Index}-{Payload}", i, new string('x', 100));
            }
        });

        var files = Directory.GetFiles(_directory, "server-*.log");
        Assert.True(files.Length > 1, $"期望同一天产生多个日志文件，实际 {files.Length} 个");

        var datePrefix = DateTime.Now.ToString("yyyyMMdd");
        Assert.All(files, file => Assert.Contains(datePrefix, Path.GetFileName(file)));
    }

    public void Dispose()
    {
        try
        {
            if (Directory.Exists(_directory))
            {
                Directory.Delete(_directory, recursive: true);
            }
        }
        catch
        {
            // 测试清理失败不影响断言结果。
        }
    }

    private FileLoggingOptions CreateOptions(
        LogEventLevel minimumLevel,
        long fileSizeLimitBytes = 32L * 1024 * 1024,
        bool rollOnFileSizeLimit = true) => new()
        {
            Name = "server",
            Directory = _directory,
            FileName = "server-.log",
            MinimumLevel = minimumLevel,
            FileSizeLimitBytes = fileSizeLimitBytes,
            RollOnFileSizeLimit = rollOnFileSizeLimit,
            RetainedFileCount = 50,
            RetainedFileTimeLimitDays = 1
        };

    private void WriteLogs(FileLoggingOptions options, Action<Serilog.ILogger> write)
    {
        using var logger = new LoggerConfiguration()
            .MinimumLevel.Is(options.MinimumLevel)
            .WriteTo.ConfigureFileSink(options)
            .CreateLogger();
        write(logger);
    }

    private string ReadAllLogs() => string.Join(
        Environment.NewLine,
        Directory.GetFiles(_directory, "server-*.log").Select(File.ReadAllText));
}
