namespace Infrastructure.Options;

/// <summary>
/// Argon2id 密码哈希参数。默认使用 OWASP 基线组合，部署层可按承载能力覆盖。
/// </summary>
public sealed class Argon2idPasswordHasherOptions
{
    public const string SectionName = "Security:PasswordHashing:Argon2id";

    /// <summary>默认 19 MiB，单位为 KiB。</summary>
    public const int DefaultMemoryCostKib = 19_456;

    /// <summary>
    /// 内存成本，单位 KiB（1 KiB block）。
    /// Isopoh 会按 4 * Parallelism 的同步点边界对齐实际内存；默认值在 p=1/2 下已对齐。
    /// </summary>
    public int MemoryCostKib { get; set; } = DefaultMemoryCostKib;

    /// <summary>时间成本，即迭代轮数。</summary>
    public int TimeCost { get; set; } = 2;

    /// <summary>并行度，即 Argon2 lanes；同时作为实现线程数。</summary>
    public int Parallelism { get; set; } = 1;
}
