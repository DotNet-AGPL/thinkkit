using System.Globalization;

namespace Shared.MemoryGuard;

/// <summary>
/// Linux cgroup 取数：容器内以 cgroup 上限作为本进程可支配内存，
/// 并把可回收的 inactive file cache 计入剩余可用。
/// </summary>
public sealed class CgroupMemorySource : IAvailableMemorySource
{
    private const string V2Root = "/sys/fs/cgroup";
    private const string V1Root = "/sys/fs/cgroup/memory";

    private readonly string _limitPath;
    private readonly string _usagePath;
    private readonly string _statPath;
    private readonly bool _isV2;

    public CgroupMemorySource()
    {
        if (!OperatingSystem.IsLinux())
        {
            _limitPath = string.Empty;
            _usagePath = string.Empty;
            _statPath = string.Empty;
            return;
        }

        if (File.Exists(Path.Combine(V2Root, "memory.max")))
        {
            _isV2 = true;
            _limitPath = Path.Combine(V2Root, "memory.max");
            _usagePath = Path.Combine(V2Root, "memory.current");
            _statPath = Path.Combine(V2Root, "memory.stat");
        }
        else if (File.Exists(Path.Combine(V1Root, "memory.limit_in_bytes")))
        {
            _limitPath = Path.Combine(V1Root, "memory.limit_in_bytes");
            _usagePath = Path.Combine(V1Root, "memory.usage_in_bytes");
            _statPath = Path.Combine(V1Root, "memory.stat");
        }
        else
        {
            _limitPath = string.Empty;
            _usagePath = string.Empty;
            _statPath = string.Empty;
        }
    }

    /// <inheritdoc />
    public string Name => _isV2 ? "linux-cgroup-v2" : "linux-cgroup-v1";

    /// <summary>当前环境是否存在可用的 cgroup memory 控制器。</summary>
    public bool IsSupported => _limitPath.Length > 0;

    public bool TryRead(out MemorySample sample)
    {
        sample = default;

        if (_limitPath.Length == 0)
        {
            return false;
        }

        var limit = ReadNumber(_limitPath);
        var usage = ReadNumber(_usagePath);

        // v1 在未设置上限时写入接近 long.MaxValue 的哨兵值，视为不可用。
        if (limit <= 0 || usage < 0 || limit >= long.MaxValue / 2 || usage > limit)
        {
            return false;
        }

        var reclaimable = ReadInactiveFileBytes(_statPath, _isV2);
        var available = Math.Max(0, limit - usage + reclaimable);

        sample = new MemorySample(
            Name,
            limit,
            available,
            usage,
            IsContainer: true,
            IsApproximate: false);

        return true;
    }

    private static long ReadNumber(string path)
    {
        try
        {
            var text = File.ReadAllText(path).Trim();
            return long.TryParse(text, NumberStyles.Integer, CultureInfo.InvariantCulture, out var value)
                ? value
                : 0;
        }
        catch (IOException)
        {
            return 0;
        }
        catch (UnauthorizedAccessException)
        {
            return 0;
        }
    }

    private static long ReadInactiveFileBytes(string path, bool isV2)
    {
        if (path.Length == 0)
        {
            return 0;
        }

        var key = isV2 ? "inactive_file" : "total_inactive_file";

        try
        {
            foreach (var line in File.ReadLines(path))
            {
                var separator = line.IndexOf(' ');
                if (separator <= 0)
                {
                    continue;
                }

                if (!line.AsSpan(0, separator).SequenceEqual(key))
                {
                    continue;
                }

                var valueText = line.AsSpan(separator + 1).Trim();
                return long.TryParse(valueText, NumberStyles.Integer, CultureInfo.InvariantCulture, out var value)
                    ? Math.Max(0, value)
                    : 0;
            }
        }
        catch (IOException)
        {
            return 0;
        }
        catch (UnauthorizedAccessException)
        {
            return 0;
        }

        return 0;
    }
}
