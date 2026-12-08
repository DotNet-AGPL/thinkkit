using System.Collections.Concurrent;

namespace Infrastructure.Security;

/// <summary>Token 黑名单服务</summary>
[Singleton]
public class TokenBlacklistService
{
    private readonly ConcurrentDictionary<string, DateTime> _blacklist = new();

    /// <summary>检查 Token 是否在黑名单中</summary>
    public bool IsBlacklisted(string tokenId)
    {
        if (_blacklist.TryGetValue(tokenId, out var expireTime))
        {
            if (DateTime.UtcNow < expireTime)
                return true;

            _blacklist.TryRemove(tokenId, out _);
        }
        return false;
    }

    /// <summary>将 Token 加入黑名单</summary>
    public void AddToBlacklist(string tokenId, DateTime expireTime)
    {
        _blacklist.TryAdd(tokenId, expireTime);
    }

    /// <summary>清理过期的黑名单条目</summary>
    public void Cleanup()
    {
        var now = DateTime.UtcNow;
        foreach (var kvp in _blacklist)
        {
            if (now >= kvp.Value)
            {
                _blacklist.TryRemove(kvp.Key, out _);
            }
        }
    }
}
