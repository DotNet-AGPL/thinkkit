using Application.Audit.LoginHistory.Dto;
using Application.Audit.LoginHistory.Vo;
using Domain.Common;
using Domain.Identity.Aggregates.UserAggregate;

namespace Application.Audit.LoginHistory.Services;

/// <summary>登录历史服务</summary>
[Scoped]
public class LoginHistoryAppService
{
    private readonly IUserLoginHistoryRepository _repository;
    private readonly IUnitOfWork _unitOfWork;
    private readonly ITokenRevocationService _tokenRevocation;

    public LoginHistoryAppService(IUserLoginHistoryRepository repository, IUnitOfWork unitOfWork, ITokenRevocationService tokenRevocation)
    {
        _repository = repository;
        _unitOfWork = unitOfWork;
        _tokenRevocation = tokenRevocation;
    }

    /// <summary>分页查询登录历史</summary>
    public async Task<PageResult<LoginHistoryManageVo.LogVo>> QueryPagedAsync(LoginHistoryManageDto.QueryDto request)
    {
        var (items, total) = await _repository.GetPagedAsync(
            request.UserCode, request.Username, request.Phone,
            request.LoginStatus, request.LoginIp, request.DeviceType,
            request.StartTime, request.EndTime,
            request.PageNum, request.PageSize);

        return new PageResult<LoginHistoryManageVo.LogVo>
        {
            Records = items.Select(x => LoginHistoryManageVo.LogVo.From(x)).ToList(),
            Total = total,
            Size = request.PageSize,
            Current = request.PageNum
        };
    }

    /// <summary>通过TokenId获取活跃会话</summary>
    public async Task<LoginHistoryManageVo.LogVo?> GetActiveSessionByTokenIdAsync(string tokenId)
    {
        if (string.IsNullOrEmpty(tokenId)) return null;
        var item = await _repository.GetByTokenIdAsync(tokenId);
        return item == null ? null : LoginHistoryManageVo.LogVo.From(item);
    }

    /// <summary>获取登录统计</summary>
    public async Task<LoginHistoryManageVo.StatisticsVo> GetLoginStatisticsAsync(DateTime start, DateTime end)
    {
        var (total, success, failed) = await _repository.CountByStatusAsync(start, end);
        var todayStart = DateTime.Today;
        var todayCount = await _repository.CountByDateRangeAsync(todayStart, DateTime.Now);
        var weekStart = DateTime.Today.AddDays(-(int)DateTime.Today.DayOfWeek);
        var weekCount = await _repository.CountByDateRangeAsync(weekStart, DateTime.Now);
        var monthStart = new DateTime(DateTime.Today.Year, DateTime.Today.Month, 1);
        var monthCount = await _repository.CountByDateRangeAsync(monthStart, DateTime.Now);
        var activeUsers = await _repository.CountActiveUsersAsync(start, end);
        var uniqueIps = await _repository.CountUniqueIpsAsync(start, end);

        var records = await _repository.GetByDateRangeAsync(start, end);

        var dailyCounts = records
            .GroupBy(h => h.LoginTime.Date)
            .Select(g => new LoginHistoryManageVo.DailyCountVo
            {
                Date = g.Key,
                Count = g.Count(),
                SuccessCount = g.Count(h => h.LoginStatus == UserLoginHistory.LoginStatusEnum.SUCCESS),
                FailedCount = g.Count(h => h.LoginStatus == UserLoginHistory.LoginStatusEnum.FAILED)
            })
            .OrderBy(d => d.Date)
            .ToList();

        var browserStats = records
            .Where(h => !string.IsNullOrEmpty(h.Browser))
            .GroupBy(h => h.Browser!)
            .ToDictionary(g => g.Key, g => (long)g.Count());

        var osStats = records
            .Where(h => !string.IsNullOrEmpty(h.Os))
            .GroupBy(h => h.Os!)
            .ToDictionary(g => g.Key, g => (long)g.Count());

        var deviceStats = records
            .GroupBy(h => h.DeviceType.ToString())
            .ToDictionary(g => g.Key, g => (long)g.Count());

        return new LoginHistoryManageVo.StatisticsVo
        {
            TotalLoginCount = total,
            SuccessLoginCount = success,
            FailedLoginCount = failed,
            TodayLoginCount = todayCount,
            WeekLoginCount = weekCount,
            MonthLoginCount = monthCount,
            ActiveUserCount = activeUsers,
            UniqueIpCount = uniqueIps,
            DailyLoginCounts = dailyCounts,
            BrowserStatistics = browserStats,
            OsStatistics = osStats,
            DeviceTypeStatistics = deviceStats
        };
    }

    /// <summary>强制下线</summary>
    public async Task ForceLogoutAsync(long historyId)
    {
        var tokenId = await _repository.ForceLogoutAsync(historyId);
        await _unitOfWork.CommitAsync();
        // 立即吊销 Token，使强制下线后旧 Token 不再通过鉴权
        if (!string.IsNullOrEmpty(tokenId))
            _tokenRevocation.Revoke(tokenId);
    }

    /// <summary>清理历史记录</summary>
    public async Task<int> CleanupOldRecordsAsync(DateTime beforeDate)
    {
        var count = await _repository.CleanupOldRecordsAsync(beforeDate);
        await _unitOfWork.CommitAsync();
        return count;
    }

    /// <summary>用户名搜索建议</summary>
    public async Task<List<string>> GetUsernameSuggestionsAsync(string keyword, int limit = 10)
    {
        return await _repository.GetUsernameSuggestionsAsync(keyword, limit);
    }
}