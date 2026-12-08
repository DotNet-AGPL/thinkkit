using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Text;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.Tokens;
using Domain.Common;
using Infrastructure.Options;

namespace Infrastructure.Security;

/// <summary>JWT 服务</summary>
[Singleton(typeof(IJwtService))]
public class JwtService : IJwtService
{
    private readonly JwtOptions _options;

    public JwtService(IOptions<JwtOptions> options)
    {
        _options = options.Value;
    }

    /// <inheritdoc />
    public TimeSpan TokenExpiration => TimeSpan.FromMilliseconds(_options.Expiration);

    /// <summary>生成 JWT Token</summary>
    public string GenerateToken(string username, string userCode, string tokenId, bool isAdmin = false)
    {
        var key = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(_options.Secret));
        var credentials = new SigningCredentials(key, SecurityAlgorithms.HmacSha256);

        var claims = new[]
        {
            new Claim(JwtRegisteredClaimNames.Sub, username),
            new Claim("userCode", userCode),
            new Claim("username", username),
            new Claim("tokenId", tokenId),
            new Claim("isAdmin", isAdmin ? "true" : "false"),
            new Claim(JwtRegisteredClaimNames.Jti, Guid.NewGuid().ToString()),
            new Claim(JwtRegisteredClaimNames.Iat, DateTimeOffset.UtcNow.ToUnixTimeSeconds().ToString())
        };

        var token = new JwtSecurityToken(
            claims: claims,
            expires: DateTime.UtcNow.AddMilliseconds(_options.Expiration),
            signingCredentials: credentials
        );

        return new JwtSecurityTokenHandler().WriteToken(token);
    }

    /// <summary>从 Token 获取用户编码</summary>
    public string? GetUserCodeFromToken(string token)
    {
        var principal = GetPrincipalFromToken(token);
        return principal?.FindFirst("userCode")?.Value;
    }

    /// <summary>从 Token 获取用户名</summary>
    public string? GetUsernameFromToken(string token)
    {
        var principal = GetPrincipalFromToken(token);
        return principal?.FindFirst("username")?.Value;
    }

    /// <summary>从 Token 获取 TokenID</summary>
    public string? GetTokenIdFromToken(string token)
    {
        var principal = GetPrincipalFromToken(token);
        return principal?.FindFirst("tokenId")?.Value;
    }

    private ClaimsPrincipal? GetPrincipalFromToken(string token)
    {
        var tokenHandler = new JwtSecurityTokenHandler();
        var key = Encoding.UTF8.GetBytes(_options.Secret);

        try
        {
            var principal = tokenHandler.ValidateToken(token, new TokenValidationParameters
            {
                ValidateIssuerSigningKey = true,
                IssuerSigningKey = new SymmetricSecurityKey(key),
                ValidateIssuer = false,
                ValidateAudience = false,
                ClockSkew = TimeSpan.Zero
            }, out _);

            return principal;
        }
        catch
        {
            return null;
        }
    }
}
