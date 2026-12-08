namespace Domain.Common;

/// <summary>JWT 服务端口（由基础设施实现，供应用/领域内层依赖此抽象）</summary>
public interface IJwtService
{
    /// <summary>令牌有效期</summary>
    TimeSpan TokenExpiration { get; }

    /// <summary>生成 JWT Token</summary>
    string GenerateToken(string username, string userCode, string tokenId, bool isAdmin = false);
}
