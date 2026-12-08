using Mediator;
using Microsoft.AspNetCore.Http;
using Application.Auth.Dto;
using Application.Auth.Requests;
using Application.Auth.Services;
using Domain.Common;
using Domain.Identity.Aggregates.UserAggregate;

namespace Application.Auth.Handlers;

/// <summary>登录处理器</summary>
public class LoginHandler : IRequestHandler<LoginRequest, JwtResponse>
{
    private readonly CredentialVerifier _credentialVerifier;
    private readonly IJwtService _jwtService;
    private readonly IUserLoginHistoryRepository _loginHistoryRepository;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IHttpContextAccessor _httpContextAccessor;

    public LoginHandler(
        CredentialVerifier credentialVerifier,
        IJwtService jwtService,
        IUserLoginHistoryRepository loginHistoryRepository,
        IUnitOfWork unitOfWork,
        IHttpContextAccessor httpContextAccessor)
    {
        _credentialVerifier = credentialVerifier;
        _jwtService = jwtService;
        _loginHistoryRepository = loginHistoryRepository;
        _unitOfWork = unitOfWork;
        _httpContextAccessor = httpContextAccessor;
    }

    public async ValueTask<JwtResponse> Handle(LoginRequest request, CancellationToken cancellationToken)
    {
        var user = await _credentialVerifier.VerifyAsync(request.LoginName, request.Password);

        var tokenId = Guid.NewGuid().ToString("N");
        var token = _jwtService.GenerateToken(user.UserName!, user.Code, tokenId, user.IsAdmin);

        await RecordLoginSuccessAsync(user, tokenId);

        return JwtResponse.From(user, token);
    }

    /// <summary>记录登录成功历史（用于在线用户统计）</summary>
    private async Task RecordLoginSuccessAsync(User user, string tokenId)
    {
        var context = _httpContextAccessor.HttpContext;
        var now = DateTime.Now;
        var userAgent = context?.Request.Headers["User-Agent"].ToString();

        var history = new UserLoginHistory
        {
            UserCode = user.Code,
            Username = user.UserName,
            Phone = user.PhoneNumber,
            TokenId = tokenId,
            IpAddress = GetClientIp(context),
            LoginTime = now,
            LastAccessTime = now,
            TokenExpireTime = now.Add(_jwtService.TokenExpiration),
            LoginStatus = UserLoginHistory.LoginStatusEnum.SUCCESS,
            UserAgent = userAgent
        };

        history.FillFromUserAgent(userAgent);

        _loginHistoryRepository.Add(history);
        await _unitOfWork.CommitAsync();
    }

    private static string? GetClientIp(HttpContext? context)
    {
        if (context == null)
            return null;

        var ip = context.Request.Headers["X-Forwarded-For"].FirstOrDefault();
        if (string.IsNullOrWhiteSpace(ip))
            ip = context.Request.Headers["X-Real-IP"].FirstOrDefault();
        if (string.IsNullOrWhiteSpace(ip))
            ip = context.Connection.RemoteIpAddress?.ToString();

        if (!string.IsNullOrWhiteSpace(ip) && ip.Contains(','))
            ip = ip.Split(',')[0].Trim();

        return ip;
    }
}
