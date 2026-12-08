using Microsoft.EntityFrameworkCore;
using Infrastructure.Persistence;
using Domain.Identity.Aggregates.UserAggregate;
using Domain.Common;

namespace Infrastructure.Persistence.Repositories.Identity;

/// <summary>登录历史仓库实现</summary>
[Scoped(typeof(IUserLoginHistoryRepository))]
public class UserLoginHistoryRepository : RepositoryBase<UserLoginHistory>, IUserLoginHistoryRepository
{
    public UserLoginHistoryRepository(AppDbContext dbContext) : base(dbContext)
    {
    }

    public async Task<UserLoginHistory?> GetByTokenIdAsync(string tokenId)
    {
        return await Entities.Current().FirstOrDefaultAsync(h => h.TokenId == tokenId && !h.Deleted);
    }

    public async Task<(List<UserLoginHistory> Items, int Total)> GetPagedAsync(
        string? userCode, string? username, string? phone, string? loginStatus,
        string? loginIp, string? deviceType, DateTime? startTime, DateTime? endTime,
        int pageNum, int pageSize)
    {
        var query = Entities.Current();

        if (!string.IsNullOrEmpty(userCode))
            query = query.Where(h => h.UserCode == userCode);
        if (!string.IsNullOrEmpty(username))
            query = query.Where(h => h.Username != null && h.Username.Contains(username));
        if (!string.IsNullOrEmpty(phone))
            query = query.Where(h => h.Phone != null && h.Phone.Contains(phone));
        if (!string.IsNullOrEmpty(loginStatus))
        {
            if (Enum.TryParse<UserLoginHistory.LoginStatusEnum>(loginStatus, true, out var status))
                query = query.Where(h => h.LoginStatus == status);
        }
        if (!string.IsNullOrEmpty(loginIp))
            query = query.Where(h => h.IpAddress != null && h.IpAddress.Contains(loginIp));
        if (!string.IsNullOrEmpty(deviceType))
            query = query.Where(h => h.DeviceType.ToString() == deviceType);
        if (startTime.HasValue)
            query = query.Where(h => h.LoginTime >= startTime.Value);
        if (endTime.HasValue)
            query = query.Where(h => h.LoginTime <= endTime.Value);

        var total = await query.CountAsync();
        var items = await query
            .OrderByDescending(h => h.LoginTime)
            .Skip((pageNum - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync();

        return (items, total);
    }

    public async Task<List<UserLoginHistory>> GetActiveSessionsAsync(string userCode)
    {
        return await Entities.Current()
            .Where(h => h.UserCode == userCode && h.LogoutTime == null && !h.Deleted)
            .OrderByDescending(h => h.LoginTime)
            .ToListAsync();
    }

    public async Task<(long Total, long Success, long Failed)> CountByStatusAsync(DateTime start, DateTime end)
    {
        var query = Entities.Current().Where(h => !h.Deleted && h.LoginTime >= start && h.LoginTime <= end);
        var total = await query.LongCountAsync();
        var success = await query.Where(h => h.LoginStatus == UserLoginHistory.LoginStatusEnum.SUCCESS).LongCountAsync();
        var failed = await query.Where(h => h.LoginStatus == UserLoginHistory.LoginStatusEnum.FAILED).LongCountAsync();
        return (total, success, failed);
    }

    public async Task<long> CountByDateRangeAsync(DateTime start, DateTime end)
    {
        return await Entities.Current()
            .Where(h => !h.Deleted && h.LoginTime >= start && h.LoginTime <= end)
            .LongCountAsync();
    }

    public async Task<long> CountActiveUsersAsync(DateTime start, DateTime end)
    {
        return await Entities.Current()
            .Where(h => !h.Deleted && h.LoginTime >= start && h.LoginTime <= end)
            .Select(h => h.UserCode)
            .Distinct()
            .LongCountAsync();
    }

    public async Task<long> CountUniqueIpsAsync(DateTime start, DateTime end)
    {
        return await Entities.Current()
            .Where(h => !h.Deleted && h.LoginTime >= start && h.LoginTime <= end && h.IpAddress != null)
            .Select(h => h.IpAddress)
            .Distinct()
            .LongCountAsync();
    }

    public async Task<List<UserLoginHistory>> GetByDateRangeAsync(DateTime start, DateTime end)
    {
        return await Entities.Current()
            .Where(h => !h.Deleted && h.LoginTime >= start && h.LoginTime <= end)
            .ToListAsync();
    }

    public async Task<List<string>> GetUsernameSuggestionsAsync(string keyword, int limit)
    {
        return await Entities.Current()
            .Where(h => !h.Deleted && h.Username != null && h.Username.StartsWith(keyword))
            .Select(h => h.Username!)
            .Distinct()
            .Take(limit)
            .ToListAsync();
    }

    public async Task<int> CleanupOldRecordsAsync(DateTime beforeDate)
    {
        var records = await Entities.Current()
            .Where(h => !h.Deleted && h.LoginTime < beforeDate)
            .ToListAsync();

        foreach (var record in records)
        {
            Delete(record);   // 原地软删除
        }

        return records.Count;
    }

    public async Task<string?> ForceLogoutAsync(long historyId)
    {
        var record = await Entities.Current().FirstOrDefaultAsync(h => h.Id == historyId && !h.Deleted);
        if (record != null && record.LogoutTime == null)
        {
            var next = record.Copy();
            next.LogoutTime = DateTime.Now;
            Update(record, next);
            return record.TokenId;
        }
        return null;
    }

    private IQueryable<UserLoginHistory> OnlineQuery()
    {
        var now = DateTime.Now;
        return Entities.Current().Where(h => !h.Deleted
            && h.LoginStatus == UserLoginHistory.LoginStatusEnum.SUCCESS
            && h.LogoutTime == null
            && h.TokenExpireTime != null && h.TokenExpireTime > now
            && h.TokenId != null);
    }

    public async Task<(List<UserLoginHistory> Items, int Total)> GetOnlinePagedAsync(string? username, string? phone, string? deviceType, int pageNum, int pageSize)
    {
        var query = OnlineQuery();

        if (!string.IsNullOrEmpty(username))
            query = query.Where(h => h.Username != null && h.Username.Contains(username));
        if (!string.IsNullOrEmpty(phone))
            query = query.Where(h => h.Phone != null && h.Phone.Contains(phone));
        if (!string.IsNullOrEmpty(deviceType) && Enum.TryParse<UserLoginHistory.DeviceTypeEnum>(deviceType, true, out var device))
            query = query.Where(h => h.DeviceType == device);

        var total = await query.CountAsync();
        var items = await query
            .OrderByDescending(h => h.LoginTime)
            .Skip((pageNum - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync();

        return (items, total);
    }

    public async Task<long> CountOnlineSessionsAsync()
    {
        return await OnlineQuery().LongCountAsync();
    }

    public async Task<long> CountOnlineUsersAsync()
    {
        return await OnlineQuery().Select(h => h.UserCode).Distinct().LongCountAsync();
    }

    public async Task<Dictionary<string, long>> CountOnlineByDeviceTypeAsync()
    {
        var groups = await OnlineQuery()
            .GroupBy(h => h.DeviceType)
            .Select(g => new { DeviceType = g.Key, Count = g.LongCount() })
            .ToListAsync();

        return groups.ToDictionary(g => g.DeviceType.ToString(), g => g.Count);
    }

    public async Task<int> ForceLogoutByTokenIdAsync(string tokenId)
    {
        var records = await Entities.Current()
            .Where(h => h.TokenId == tokenId && !h.Deleted && h.LogoutTime == null)
            .ToListAsync();

        if (records.Count == 0)
            return 0;

        var now = DateTime.Now;
        foreach (var record in records)
        {
            var next = record.Copy();
            next.LogoutTime = now;
            Update(record, next);
        }
        return records.Count;
    }
}
