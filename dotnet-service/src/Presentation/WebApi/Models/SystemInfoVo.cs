using PolyType;

namespace Presentation.Models;

/// <summary>系统信息响应</summary>
[GenerateShape]
public partial class SystemInfoVo
{
    // ===== 主机信息 =====
    /// <summary>机器名称</summary>
    public string MachineName { get; set; } = string.Empty;

    /// <summary>操作系统版本</summary>
    public string OsVersion { get; set; } = string.Empty;

    /// <summary>系统架构</summary>
    public string OsArchitecture { get; set; } = string.Empty;

    /// <summary>处理器标识（部分平台可能为空）</summary>
    public string? ProcessorIdentifier { get; set; }

    /// <summary>处理器核心数</summary>
    public int ProcessorCount { get; set; }

    /// <summary>本地时区</summary>
    public string TimeZone { get; set; } = string.Empty;

    /// <summary>主机启动时间</summary>
    public DateTime HostBootTime { get; set; }

    /// <summary>主机运行时长（秒）</summary>
    public long HostUptimeSeconds { get; set; }

    /// <summary>磁盘列表</summary>
    public List<DiskVo> Disks { get; set; } = new();

    // ===== 应用信息 =====
    /// <summary>应用版本</summary>
    public string AppVersion { get; set; } = string.Empty;

    /// <summary>运行环境（Development/Production 等）</summary>
    public string EnvironmentName { get; set; } = string.Empty;

    /// <summary>运行时版本</summary>
    public string RuntimeVersion { get; set; } = string.Empty;

    /// <summary>运行时描述</summary>
    public string FrameworkDescription { get; set; } = string.Empty;

    /// <summary>进程架构</summary>
    public string ProcessArchitecture { get; set; } = string.Empty;

    /// <summary>进程启动时间（受限环境可能为空）</summary>
    public DateTime? ProcessStartTime { get; set; }

    /// <summary>进程运行时长（秒）</summary>
    public long? ProcessUptimeSeconds { get; set; }

    /// <summary>线程数</summary>
    public int ThreadCount { get; set; }

    /// <summary>工作集内存（字节）</summary>
    public long WorkingSet { get; set; }

    /// <summary>私有内存（字节）</summary>
    public long PrivateMemory { get; set; }

    /// <summary>托管内存（字节）</summary>
    public long ManagedMemory { get; set; }

    /// <summary>GC 可用内存上限（字节）</summary>
    public long GcAvailableMemory { get; set; }

    /// <summary>数据库提供程序</summary>
    public string? DbProvider { get; set; }

    /// <summary>应用根目录</summary>
    public string BaseDirectory { get; set; } = string.Empty;

    /// <summary>文件存储目录</summary>
    public string StoragePath { get; set; } = string.Empty;

    /// <summary>运行参数（白名单环境变量；key 为原始变量名，value 可为 null）</summary>
    public Dictionary<string, string?> ContainerEnv { get; set; } = new();

    /// <summary>磁盘信息（内嵌）</summary>
    [GenerateShape]
    public partial class DiskVo
    {
        /// <summary>盘符</summary>
        public string Name { get; set; } = string.Empty;

        /// <summary>卷标</summary>
        public string VolumeLabel { get; set; } = string.Empty;

        /// <summary>文件系统</summary>
        public string DriveFormat { get; set; } = string.Empty;

        /// <summary>总容量（字节）</summary>
        public long TotalBytes { get; set; }

        /// <summary>可用空间（字节）</summary>
        public long FreeBytes { get; set; }

        /// <summary>已用空间（字节）</summary>
        public long UsedBytes { get; set; }

        /// <summary>使用率（%）</summary>
        public double UsagePercent { get; set; }
    }
}
