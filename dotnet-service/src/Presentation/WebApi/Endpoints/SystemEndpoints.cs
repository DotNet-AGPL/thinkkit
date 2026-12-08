using Shared.Authorization;
using System.Diagnostics;
using System.Reflection;
using System.Runtime.InteropServices;
using Domain.Common;
using Infrastructure.Options;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.RateLimiting;
using Microsoft.AspNetCore.Routing;
using Microsoft.Extensions.Hosting;
using Microsoft.Extensions.Options;
using Presentation.Models;
using Presentation.Results;

namespace Presentation.Endpoints;

/// <summary>系统信息接口</summary>
public static class SystemEndpoints
{
    /// <summary>运行参数白名单环境变量（增删只需改此处）</summary>
    private static readonly string[] ContainerEnvWhitelist =
    {
        "DOTNET_RUNNING_IN_CONTAINER",
        "KUBERNETES_SERVICE_HOST",
        "KUBERNETES_SERVICE_PORT",
        "POD_NAME",
        "POD_NAMESPACE",
        "NODE_NAME",
        "HOSTNAME",
        "TZ",
        "ASPNETCORE_ENVIRONMENT"
    };

    /// <summary>注册系统端点</summary>
    public static RouteGroupBuilder MapSystemEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/system")
            .AllowAnyAuthenticated()
            .WithTags("System");

        group.MapGet("/info", (
                IHostEnvironment environment,
                IOptions<StorageOptions> storageOptions,
                IOptions<DatabaseOptions> databaseOptions) =>
            {
                var systemInfo = BuildSystemInfo(environment, storageOptions.Value, databaseOptions.Value);
                return Result<SystemInfoVo>.Success(systemInfo).ToApiResult();
            })
            .RequireAuthorization("Admin");

        group.MapGet("/health", () =>
                Result<HealthVo>.Success(new HealthVo { Status = "ok" }).ToApiResult())
            .DisableRateLimiting();

        return group;
    }

    /// <summary>构造系统信息响应</summary>
    private static SystemInfoVo BuildSystemInfo(
        IHostEnvironment environment,
        StorageOptions storageOptions,
        DatabaseOptions databaseOptions)
    {
        var now = DateTime.Now;

        // 进程信息（受限环境可能取不到，取不到则保持兜底值）
        DateTime? processStartTime = null;
        long privateMemory = 0;
        int threadCount = 0;
        try
        {
            var proc = Process.GetCurrentProcess();
            processStartTime = proc.StartTime;
            privateMemory = proc.PrivateMemorySize64;
            threadCount = proc.Threads.Count;
        }
        catch
        {
            // 忽略：保持 null
        }

        var processUptimeSeconds = processStartTime.HasValue
            ? (long)Math.Max(0, (now - processStartTime.Value).TotalSeconds)
            : (long?)null;

        // 主机（机器）运行时长
        long hostUptimeSeconds = 0;
        try
        {
            hostUptimeSeconds = Environment.TickCount64 / 1000;
        }
        catch
        {
            // 忽略：某些环境不支持
        }
        var hostBootTime = now.AddSeconds(-hostUptimeSeconds);

        var appVersion = Assembly.GetEntryAssembly()?.GetName().Version?.ToString() ?? "1.0.0.0";

        var gcInfo = GC.GetGCMemoryInfo();

        return new SystemInfoVo
        {
            // 主机信息
            MachineName = Environment.MachineName,
            OsVersion = Environment.OSVersion.ToString(),
            OsArchitecture = RuntimeInformation.OSArchitecture.ToString(),
            ProcessorIdentifier = SafeGetProcessorIdentifier(),
            ProcessorCount = Environment.ProcessorCount,
            TimeZone = SafeGetTimeZone(),
            HostBootTime = hostBootTime,
            HostUptimeSeconds = hostUptimeSeconds,
            Disks = GetDisks(),

            // 应用信息
            AppVersion = appVersion,
            EnvironmentName = environment.EnvironmentName,
            RuntimeVersion = Environment.Version.ToString(),
            FrameworkDescription = RuntimeInformation.FrameworkDescription,
            ProcessArchitecture = RuntimeInformation.ProcessArchitecture.ToString(),
            ProcessStartTime = processStartTime,
            ProcessUptimeSeconds = processUptimeSeconds,
            ThreadCount = threadCount,
            WorkingSet = Environment.WorkingSet,
            PrivateMemory = privateMemory,
            ManagedMemory = GC.GetTotalMemory(false),
            GcAvailableMemory = gcInfo.TotalAvailableMemoryBytes,
            DbProvider = databaseOptions.Provider,
            BaseDirectory = AppContext.BaseDirectory,
            StoragePath = storageOptions.ResolveBasePath(),

            // 运行参数（仅读取白名单环境变量，不做任何是否容器的判定）
            ContainerEnv = ContainerEnvWhitelist.ToDictionary(name => name, name => Env(name))
        };
    }

    /// <summary>读取白名单环境变量（不存在或失败返回 null）</summary>
    private static string? Env(string name)
    {
        try
        {
            return Environment.GetEnvironmentVariable(name);
        }
        catch
        {
            return null;
        }
    }

    /// <summary>处理器标识（部分平台为空）</summary>
    private static string? SafeGetProcessorIdentifier()
    {
        try
        {
            return Environment.GetEnvironmentVariable("PROCESSOR_IDENTIFIER");
        }
        catch
        {
            return null;
        }
    }

    /// <summary>本地时区（失败返回空）</summary>
    private static string SafeGetTimeZone()
    {
        try
        {
            return TimeZoneInfo.Local.DisplayName;
        }
        catch
        {
            return string.Empty;
        }
    }

    /// <summary>固定磁盘列表（跨平台，失败项跳过）</summary>
    private static List<SystemInfoVo.DiskVo> GetDisks()
    {
        var list = new List<SystemInfoVo.DiskVo>();
        try
        {
            foreach (var drive in DriveInfo.GetDrives())
            {
                try
                {
                    if (drive.DriveType != DriveType.Fixed || !drive.IsReady)
                        continue;

                    var total = drive.TotalSize;
                    var free = drive.TotalFreeSpace;
                    var used = total - free;

                    list.Add(new SystemInfoVo.DiskVo
                    {
                        Name = drive.Name,
                        VolumeLabel = drive.VolumeLabel,
                        DriveFormat = drive.DriveFormat,
                        TotalBytes = total,
                        FreeBytes = free,
                        UsedBytes = used,
                        UsagePercent = total > 0 ? Math.Round((double)used / total * 100, 1) : 0
                    });
                }
                catch
                {
                    // 单个磁盘读取失败时跳过
                }
            }
        }
        catch
        {
            // 忽略：不支持的环境
        }
        return list;
    }
}
