using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Identity;
using Domain.Common;
using Domain.Identity.Aggregates.UserAggregate;

namespace Application.Auth.Services;

/// <summary>
/// 公开接口用的账号口令校验：仅校验口令哈希，**不登录、不累加 AccessFailedCount、不触发锁定**。
/// 供"以账号口令换取公开数据"的接口统一复用（客户端心跳上报、日程页等）。
/// </summary>
[Scoped]
public class CredentialVerifier
{
    private readonly IUserRepository _userRepository;
    private readonly UserManager<User> _userManager;

    public CredentialVerifier(
        IUserRepository userRepository,
        UserManager<User> userManager)
    {
        _userRepository = userRepository;
        _userManager = userManager;
    }

    /// <summary>校验账号口令并返回用户；失败抛 <see cref="BusinessException"/></summary>
    public async Task<User> VerifyAsync(string? userName, string? password)
    {
        if (string.IsNullOrEmpty(userName) || string.IsNullOrEmpty(password))
            throw new BusinessException(StatusCodes.Status401Unauthorized, "用户名或密码错误");

        var user = await _userRepository.GetByUsernameAsync(userName!);
        if (user == null)
            throw new BusinessException(StatusCodes.Status401Unauthorized, "用户名或密码错误");

        if (user.Status != User.StatusEnum.ENABLED)
            throw new BusinessException(StatusCodes.Status403Forbidden, "账户未启用");

        if (await _userManager.IsLockedOutAsync(user))
            throw new BusinessException(StatusCodes.Status403Forbidden, "账户已锁定，请稍后再试");

        // CheckPasswordAsync 仅校验口令哈希，不累加 AccessFailedCount、不触发锁定。
        if (!await _userManager.CheckPasswordAsync(user, password!))
            throw new BusinessException(StatusCodes.Status401Unauthorized, "用户名或密码错误");

        return user;
    }
}
