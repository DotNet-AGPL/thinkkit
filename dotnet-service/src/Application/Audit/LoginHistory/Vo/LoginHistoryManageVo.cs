using Riok.Mapperly.Abstractions;
using PolyType;
using UserLoginHistoryEntity = Domain.Identity.Aggregates.UserAggregate.UserLoginHistory;

namespace Application.Audit.LoginHistory.Vo;

/// <summary>登录历史管理页 - 视图对象</summary>
[GenerateShape]
public partial class LoginHistoryManageVo
{
    /// <summary>用户登录历史</summary>
    [GenerateShape]
    public partial class LogVo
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
        public string? LoginStatus { get; set; }
        public string? FailReason { get; set; }
        public DateTime? LogoutTime { get; set; }
        public long? OnlineDuration { get; set; }
        public string? TokenId { get; set; }
        public string? UserAgent { get; set; }
        public DateTime CreateTime { get; set; }

        /// <summary>从实体构建（<paramref name="onlineDuration"/> 为在线时长，由调用方计算后传入）</summary>
        public static LogVo From(UserLoginHistoryEntity entity, long? onlineDuration) => Mapper.Map(entity, onlineDuration);

        /// <summary>从实体构建（在线时长：已登出取「登出-登录」，未登出取「当前-登录」）</summary>
        public static LogVo From(UserLoginHistoryEntity entity)
            => From(entity, (long)((entity.LogoutTime ?? DateTime.Now) - entity.LoginTime).TotalMinutes);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapProperty(nameof(UserLoginHistoryEntity.IpAddress), nameof(LogVo.LoginIp))]
            [MapProperty(nameof(UserLoginHistoryEntity.Location), nameof(LogVo.LoginLocation))]
            public static partial LogVo Map(UserLoginHistoryEntity entity, long? onlineDuration);
        }
        #endregion
    }

    /// <summary>每日登录次数</summary>
    [GenerateShape]
    public partial class DailyCountVo
    {
        public DateTime Date { get; set; }
        public long Count { get; set; }
        public long SuccessCount { get; set; }
        public long FailedCount { get; set; }
    }

    /// <summary>登录历史统计信息</summary>
    [GenerateShape]
    public partial class StatisticsVo
    {
        public long TotalLoginCount { get; set; }
        public long SuccessLoginCount { get; set; }
        public long FailedLoginCount { get; set; }
        public long TodayLoginCount { get; set; }
        public long WeekLoginCount { get; set; }
        public long MonthLoginCount { get; set; }
        public long ActiveUserCount { get; set; }
        public long UniqueIpCount { get; set; }
        public List<DailyCountVo> DailyLoginCounts { get; set; } = new();
        public Dictionary<string, long> BrowserStatistics { get; set; } = new();
        public Dictionary<string, long> OsStatistics { get; set; } = new();
        public Dictionary<string, long> DeviceTypeStatistics { get; set; } = new();
    }
}
