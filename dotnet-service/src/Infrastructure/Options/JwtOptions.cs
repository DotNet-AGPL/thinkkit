namespace Infrastructure.Options;

/// <summary>JWT 配置选项</summary>
public class JwtOptions
{
    /// <summary>配置节名称</summary>
    public const string SectionName = "Jwt";

    /// <summary>密钥</summary>
    public string Secret { get; set; } = string.Empty;

    /// <summary>过期时间（毫秒）</summary>
    public long Expiration { get; set; } = 86400000;
}
