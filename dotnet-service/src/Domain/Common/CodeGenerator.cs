namespace Domain.Common;

/// <summary>默认编码生成：yyyyMMddHHmmssfff + 原子递增序号（线程安全）</summary>
internal static class CodeGenerator
{
    private static long _sequence;

    /// <summary>生成默认编码</summary>
    public static string TimestampSeq()
        => $"{DateTime.Now:yyyyMMddHHmmssfff}{Interlocked.Increment(ref _sequence):D4}";
}
