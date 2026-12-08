using Microsoft.Extensions.Caching.Memory;

namespace Shared.Caching;

/// <summary>内存缓存读取扩展</summary>
public static class MemoryCacheExtensions
{
    /// <summary>
    /// 缓存优先读取：命中直接返回；未命中执行回源工厂并把结果写入缓存。
    /// <para>工厂不应返回 null（否则每次都会回源）；需要缓存空结果时请约定哨兵值。</para>
    /// </summary>
    public static async Task<T> GetOrCreateAsync<T>(
        this IMemoryCache cache,
        string key,
        TimeSpan ttl,
        Func<Task<T>> factory)
    {
        if (cache.TryGetValue(key, out T? cached) && cached is not null)
            return cached;

        var value = await factory();
        cache.Set(key, value, ttl);
        return value;
    }
}
