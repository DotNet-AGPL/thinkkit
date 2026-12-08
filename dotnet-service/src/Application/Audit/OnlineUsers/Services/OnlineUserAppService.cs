using Application.Audit.OnlineUsers.Dto;
using Application.Audit.OnlineUsers.Vo;
using Domain.Common;
using Domain.Identity.Aggregates.UserAggregate;

namespace Application.Audit.OnlineUsers.Services;

/// <summary>在线用户服务（基于登录历史，在线条件：logout_time 为空且 token 未过期）</summary>
[Scoped]
public class OnlineUserAppService
{
    private readonly IUserLoginHistoryRepository _repository;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ITokenRevocationService _tokenRevocation;

    public OnlineUserAppService(IUserLoginHistoryRepository repository, IUnitOfWork unitOfWork, ITokenRevocationService tokenRevocation)
    {
        _repository = repository;
        _unitOfWork = unitOfWork;
        _tokenRevocation = tokenRevocation;
    }

    /// <summary>分页查询在线用户</summary>
    public async Task<PageResult<OnlineUserManageVo.UserVo>> GetOnlineUsersAsync(OnlineUserManageDto.QueryDto request)
    {
        var (items, total) = await _repository.GetOnlinePagedAsync(
            request.Username, request.Phone, request.DeviceType, request.PageNum, request.PageSize);

        return new PageResult<OnlineUserManageVo.UserVo>
        {
            Records = items.Select(OnlineUserManageVo.UserVo.From).ToList(),
            Total = total,
            Size = request.PageSize,
            Current = request.PageNum
        };
    }

    /// <summary>获取在线用户统计信息</summary>
    public async Task<OnlineUserManageVo.StatisticsVo> GetStatisticsAsync()
    {
        var sessionCount = await _repository.CountOnlineSessionsAsync();
        var userCount = await _repository.CountOnlineUsersAsync();
        var deviceStats = await _repository.CountOnlineByDeviceTypeAsync();

        return new OnlineUserManageVo.StatisticsVo
        {
            TotalCount = sessionCount,
            SessionCount = sessionCount,
            UserCount = userCount,
            DeviceTypeStatistics = deviceStats,
            PcCount = deviceStats.GetValueOrDefault("PC"),
            MobileCount = deviceStats.GetValueOrDefault("MOBILE"),
            TabletCount = deviceStats.GetValueOrDefault("TABLET")
        };
    }

    /// <summary>强制下线指定会话</summary>
    public async Task<bool> ForceLogoutAsync(string tokenId)
    {
        if (string.IsNullOrEmpty(tokenId))
            return false;

        var count = await _repository.ForceLogoutByTokenIdAsync(tokenId);
        if (count > 0)
        {
            await _unitOfWork.CommitAsync();
            // 立即吊销 Token，使强制下线后旧 Token 不再通过鉴权
            _tokenRevocation.Revoke(tokenId);
        }
        return count > 0;
    }
}