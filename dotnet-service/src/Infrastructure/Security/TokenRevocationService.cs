using Domain.Common;
using Infrastructure.Options;
using Microsoft.Extensions.Options;

namespace Infrastructure.Security;

/// <summary>Token 吊销服务实现：将 TokenId 写入内存黑名单直到 Token 自然过期</summary>
[Scoped(typeof(ITokenRevocationService))]
public class TokenRevocationService : ITokenRevocationService
{
    private readonly TokenBlacklistService _blacklist;
    private readonly JwtOptions _jwtOptions;

    public TokenRevocationService(TokenBlacklistService blacklist, IOptions<JwtOptions> jwtOptions)
    {
        _blacklist = blacklist;
        _jwtOptions = jwtOptions.Value;
    }

    public void Revoke(string tokenId)
    {
        if (string.IsNullOrWhiteSpace(tokenId))
            return;

        var expiration = _jwtOptions.Expiration > 0
            ? _jwtOptions.Expiration
            : TimeSpan.FromDays(1).TotalMilliseconds;

        _blacklist.AddToBlacklist(tokenId, DateTime.UtcNow.AddMilliseconds(expiration));
    }
}
