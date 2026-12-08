using Domain.Identity.Aggregates.UserAggregate;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Application.Auth.Dto;

/// <summary>JWT 响应</summary>
[GenerateShape]
public partial class JwtResponse
{
    /// <summary>Token</summary>
    public string Token { get; set; } = string.Empty;

    /// <summary>Token 类型</summary>
    public string Type { get; set; } = "Bearer";

    /// <summary>用户编码</summary>
    public string UserCode { get; set; } = string.Empty;

    /// <summary>用户名</summary>
    public string Username { get; set; } = string.Empty;

    /// <summary>昵称</summary>
    public string? Nickname { get; set; }

    /// <summary>是否管理员</summary>
    public bool IsAdmin { get; set; }

    public static JwtResponse From(User user, string token)
    {
        var response = Mapper.Map(user);
        response.Token = token;
        return response;
    }

    #region Mapper 内嵌封装（私有，外部感知不到）
    [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
    private static partial class Mapper
    {
        [MapProperty(nameof(User.Code), nameof(JwtResponse.UserCode), Use = nameof(NullToEmpty))]
        [MapProperty(nameof(User.UserName), nameof(JwtResponse.Username), Use = nameof(NullToEmpty))]
        [MapperIgnoreTarget(nameof(JwtResponse.Token))]
        [MapperIgnoreTarget(nameof(JwtResponse.Type))]
        public static partial JwtResponse Map(User user);

        private static string NullToEmpty(string? value) => value ?? string.Empty;
    }
    #endregion
}
