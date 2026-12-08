namespace Shared.MemoryGuard;

/// <summary>内存取数抽象。平台实现失败时由 <see cref="FallbackMemorySource"/> 兜底。</summary>
public interface IAvailableMemorySource
{
    /// <summary>实现名称，用于启动日志与降级判断。</summary>
    string Name { get; }

    /// <summary>读取一次采样，失败返回 false。</summary>
    bool TryRead(out MemorySample sample);
}
