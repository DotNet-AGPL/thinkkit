using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Identity.Aggregates.UserAggregate;

/// <summary>用户登录历史实体</summary>
[Description("用户登录历史实体")]
[GenerateShape]
public partial class UserLoginHistory : BaseEntity, ICopyable<UserLoginHistory>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(UserLoginHistory))]
    public UserLoginHistory() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public UserLoginHistory Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial UserLoginHistory Copy(UserLoginHistory source);
    }

    /// <summary>解析设备类型（UserAgent 特征匹配；缺省 <see cref="DeviceTypeEnum.PC"/>）</summary>
    public static DeviceTypeEnum ParseDeviceType(string? ua)
    {
        if (string.IsNullOrWhiteSpace(ua))
            return DeviceTypeEnum.PC;

        var lower = ua.ToLowerInvariant();

        if (lower.Contains("miniprogram") || lower.Contains("miniprogramenv"))
            return DeviceTypeEnum.MINI_PROGRAM;
        if (lower.Contains("micromessenger"))
            return DeviceTypeEnum.APP;
        if (lower.Contains("tablet") || lower.Contains("ipad"))
            return DeviceTypeEnum.TABLET;
        if (lower.Contains("mobile") || lower.Contains("android") || lower.Contains("iphone"))
            return DeviceTypeEnum.MOBILE;

        return DeviceTypeEnum.PC;
    }

    /// <summary>按 UserAgent 填充浏览器/操作系统/设备类型（登录历史的领域规则）</summary>
    public void FillFromUserAgent(string? ua)
    {
        DeviceType = ParseDeviceType(ua);
        if (string.IsNullOrWhiteSpace(ua))
            return;

        // 浏览器
        if (ua.Contains("Edg", StringComparison.OrdinalIgnoreCase))
            Browser = "Edge";
        else if (ua.Contains("Chrome", StringComparison.OrdinalIgnoreCase))
            Browser = "Chrome";
        else if (ua.Contains("Firefox", StringComparison.OrdinalIgnoreCase))
            Browser = "Firefox";
        else if (ua.Contains("Safari", StringComparison.OrdinalIgnoreCase))
            Browser = "Safari";

        // 操作系统
        if (ua.Contains("Windows", StringComparison.OrdinalIgnoreCase))
            Os = "Windows";
        else if (ua.Contains("Android", StringComparison.OrdinalIgnoreCase))
            Os = "Android";
        else if (ua.Contains("iPhone", StringComparison.OrdinalIgnoreCase) || ua.Contains("iPad", StringComparison.OrdinalIgnoreCase))
            Os = "iOS";
        else if (ua.Contains("Mac OS X", StringComparison.OrdinalIgnoreCase) || ua.Contains("Macintosh", StringComparison.OrdinalIgnoreCase))
            Os = "macOS";
        else if (ua.Contains("Linux", StringComparison.OrdinalIgnoreCase))
            Os = "Linux";

        OperatingSystem = Os;
    }

    /// <summary>用户编码</summary>
    [Description("用户编码")]
    public string? UserCode { get; set; }

    /// <summary>用户名</summary>
    [Description("用户名")]
    public string? Username { get; set; }

    /// <summary>Token标识</summary>
    [Description("Token标识")]
    public string? TokenId { get; set; }

    /// <summary>IP地址</summary>
    [Description("IP地址")]
    public string? IpAddress { get; set; }

    /// <summary>登录地点</summary>
    [Description("登录地点")]
    public string? Location { get; set; }

    /// <summary>手机号</summary>
    [Description("手机号")]
    public string? Phone { get; set; }

    /// <summary>浏览器</summary>
    [Description("浏览器")]
    public string? Browser { get; set; }

    /// <summary>浏览器版本</summary>
    [Description("浏览器版本")]
    public string? BrowserVersion { get; set; }

    /// <summary>操作系统</summary>
    [Description("操作系统")]
    public string? Os { get; set; }

    /// <summary>操作系统完整名称</summary>
    [Description("操作系统完整名称")]
    public string? OperatingSystem { get; set; }

    /// <summary>设备类型</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("设备类型")]
    public DeviceTypeEnum DeviceType { get; set; } = DeviceTypeEnum.PC;

    /// <summary>登录状态</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("登录状态")]
    public LoginStatusEnum LoginStatus { get; set; } = LoginStatusEnum.SUCCESS;

    /// <summary>失败原因</summary>
    [Description("失败原因")]
    public string? FailReason { get; set; }

    /// <summary>登录时间</summary>
    [Description("登录时间")]
    public DateTime LoginTime { get; set; }

    /// <summary>最后访问时间</summary>
    [Description("最后访问时间")]
    public DateTime? LastAccessTime { get; set; }

    /// <summary>Token过期时间</summary>
    [Description("Token过期时间")]
    public DateTime? TokenExpireTime { get; set; }

    /// <summary>UserAgent</summary>
    [Description("UserAgent")]
    public string? UserAgent { get; set; }

    /// <summary>登出时间</summary>
    [Description("登出时间")]
    public DateTime? LogoutTime { get; set; }

    /// <summary>设备类型枚举</summary>
    public enum DeviceTypeEnum
    {
        PC,
        MOBILE,
        TABLET,
        MINI_PROGRAM,
        APP
    }

    /// <summary>登录状态枚举</summary>
    public enum LoginStatusEnum
    {
        SUCCESS,
        FAILED
    }
}
