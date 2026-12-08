using Mediator;

namespace Application.Auth.Requests;

/// <summary>登录请求</summary>
public sealed record LoginRequest : IRequest<Dto.JwtResponse>
{
    /// <summary>用户名</summary>
    public string LoginName { get; init; } = string.Empty;

    /// <summary>密码</summary>
    public string Password { get; init; } = string.Empty;
}
