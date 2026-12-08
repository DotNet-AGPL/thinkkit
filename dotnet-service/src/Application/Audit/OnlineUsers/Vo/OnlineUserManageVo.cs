using PolyType;
using UserLoginHistoryEntity = Domain.Identity.Aggregates.UserAggregate.UserLoginHistory;

namespace Application.Audit.OnlineUsers.Vo;

/// <summary>在线用户管理页 - 视图对象</summary>
[GenerateShape]
public partial class OnlineUserManageVo
{
    /// <summary>在线用户信息</summary>
    [GenerateShape]
    public partial class UserVo
    {
        public long Id { get; set; }
        public string? UserCode { get; set; }
        public string? Username { get; set; }
        public string? Phone { get; set; }
        public DateTime LoginTime { get; set; }
        public string? LoginIp { get; set; }
        public string? LoginLocation { get; set; }
        public string? Browser { get; set; }
        public string? BrowserVersion { get; set; }
        public string? OperatingSystem { get; set; }
        public string? DeviceType { get; set; }
        public string? TokenId { get; set; }
        public long? OnlineDuration { get; set; }
        public DateTime? TokenExpireTime { get; set; }
        public DateTime? LastAccessTime { get; set; }

        /// <summary>从登录历史实体构建（在线时长按「当前-登录」计算）</summary>
        public static UserVo From(UserLoginHistoryEntity h) => new()
        {
            Id = h.Id,
            UserCode = h.UserCode,
            Username = h.Username,
            Phone = h.Phone,
            LoginTime = h.LoginTime,
            LoginIp = h.IpAddress,
            LoginLocation = h.Location,
            Browser = h.Browser,
            BrowserVersion = h.BrowserVersion,
            OperatingSystem = h.OperatingSystem,
            DeviceType = h.DeviceType.ToString(),
            TokenId = h.TokenId,
            TokenExpireTime = h.TokenExpireTime,
            LastAccessTime = h.LastAccessTime,
            OnlineDuration = (long)(DateTime.Now - h.LoginTime).TotalMinutes
        };
    }

    /// <summary>在线用户统计信息</summary>
    [GenerateShape]
    public partial class StatisticsVo
    {
        public long TotalCount { get; set; }
        public long UserCount { get; set; }
        public long SessionCount { get; set; }
        public long PcCount { get; set; }
        public long MobileCount { get; set; }
        public long TabletCount { get; set; }
        public Dictionary<string, long> DeviceTypeStatistics { get; set; } = new();
    }
}
