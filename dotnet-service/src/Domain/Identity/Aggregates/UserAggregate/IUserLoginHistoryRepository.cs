using Domain.Common;
using Domain.Identity.Aggregates.UserAggregate;

namespace Domain.Identity.Aggregates.UserAggregate;

/// <summary>登录历史仓库接口</summary>
public interface IUserLoginHistoryRepository : IRepository<UserLoginHistory>
{
    /// <summary>按TokenId查询</summary>
    Task<UserLoginHistory?> GetByTokenIdAsync(string tokenId);

    /// <summary>查询用户登录历史（分页）</summary>
    Task<(List<UserLoginHistory> Items, int Total)> GetPagedAsync(
        string? userCode, string? username, string? phone, string? loginStatus,
        string? loginIp, string? deviceType, DateTime? startTime, DateTime? endTime,
        int pageNum, int pageSize);

    /// <summary>用户活跃会话（保留）</summary>
    Task<List<UserLoginHistory>> GetActiveSessionsAsync(string userCode);

    /// <summary>统计时间范围内的登录次数</summary>
    Task<(long Total, long Success, long Failed)> CountByStatusAsync(DateTime start, DateTime end);

    /// <summary>统计今日/本周/本月登录次数</summary>
    Task<long> CountByDateRangeAsync(DateTime start, DateTime end);

    /// <summary>统计活跃用户数</summary>
    Task<long> CountActiveUsersAsync(DateTime start, DateTime end);

    /// <summary>统计独立IP数</summary>
    Task<long> CountUniqueIpsAsync(DateTime start, DateTime end);

    /// <summary>获取时间范围内的所有记录（用于分组统计）</summary>
    Task<List<UserLoginHistory>> GetByDateRangeAsync(DateTime start, DateTime end);

    /// <summary>按用户名前缀搜索</summary>
    Task<List<string>> GetUsernameSuggestionsAsync(string keyword, int limit);

    /// <summary>清理指定日期之前的记录</summary>
    Task<int> CleanupOldRecordsAsync(DateTime beforeDate);

    /// <summary>强制下线（设置logoutTime），返回被下线的 TokenId（无则返回 null）</summary>
    Task<string?> ForceLogoutAsync(long historyId);

    /// <summary>分页查询在线用户（logout_time为空且token未过期）</summary>
    Task<(List<UserLoginHistory> Items, int Total)> GetOnlinePagedAsync(string? username, string? phone, string? deviceType, int pageNum, int pageSize);

    /// <summary>统计在线会话总数</summary>
    Task<long> CountOnlineSessionsAsync();

    /// <summary>统计在线用户总数（去重）</summary>
    Task<long> CountOnlineUsersAsync();

    /// <summary>按设备类型统计在线会话数</summary>
    Task<Dictionary<string, long>> CountOnlineByDeviceTypeAsync();

    /// <summary>按Token强制下线，返回影响行数</summary>
    Task<int> ForceLogoutByTokenIdAsync(string tokenId);
}
