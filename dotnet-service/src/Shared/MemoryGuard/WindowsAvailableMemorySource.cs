using System.Diagnostics;
using System.Runtime.InteropServices;

namespace Shared.MemoryGuard;

/// <summary>
/// Windows 物理机取数：可用内存取“物理可用”和“提交余量”的较小值，谁先耗尽以谁为准。
/// </summary>
public sealed class WindowsAvailableMemorySource : IAvailableMemorySource
{
    public string Name => "windows-global-memory-status";

    public bool TryRead(out MemorySample sample)
    {
        sample = default;

        if (!OperatingSystem.IsWindows())
        {
            return false;
        }

        var status = new MemoryStatusEx
        {
            Length = (uint)Marshal.SizeOf<MemoryStatusEx>()
        };

        if (!GlobalMemoryStatusEx(ref status))
        {
            return false;
        }

        var total = ToInt64(status.TotalPhys);
        var available = Math.Min(ToInt64(status.AvailablePhys), ToInt64(status.AvailablePageFile));
        var usage = GetCurrentProcessUsageBytes();

        if (total <= 0 || available < 0 || usage <= 0)
        {
            return false;
        }

        sample = new MemorySample(
            Name,
            total,
            available,
            usage,
            IsContainer: false,
            IsApproximate: false);

        return true;
    }

    private static long GetCurrentProcessUsageBytes()
    {
        try
        {
            using var process = Process.GetCurrentProcess();
            if (process.PrivateMemorySize64 > 0)
            {
                return process.PrivateMemorySize64;
            }

            if (process.WorkingSet64 > 0)
            {
                return process.WorkingSet64;
            }
        }
        catch
        {
            // 受限环境下可能无法读取进程信息，交给下面的兜底。
        }

        return Environment.WorkingSet;
    }

    private static long ToInt64(ulong value)
        => value > long.MaxValue ? long.MaxValue : (long)value;

    [StructLayout(LayoutKind.Sequential)]
    private struct MemoryStatusEx
    {
        public uint Length;
        public uint MemoryLoad;
        public ulong TotalPhys;
        public ulong AvailablePhys;
        public ulong TotalPageFile;
        public ulong AvailablePageFile;
        public ulong TotalVirtual;
        public ulong AvailableVirtual;
        public ulong AvailableExtendedVirtual;
    }

    [DllImport("kernel32.dll", SetLastError = true)]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static extern bool GlobalMemoryStatusEx(ref MemoryStatusEx lpBuffer);
}
