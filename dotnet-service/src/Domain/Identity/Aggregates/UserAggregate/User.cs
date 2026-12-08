using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;
using Microsoft.AspNetCore.Identity;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Identity.Aggregates.UserAggregate;

/// <summary>用户实体 - 聚合根</summary>
[Description("用户实体 - 聚合根")]
[GenerateShape]
public partial class User : IdentityUser<long>, IBaseEntity, ICopyable<User>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(User))]
    public User() { }

    /// <summary>版本化：生成同型副本（非反射，AOT 安全）</summary>
    public User Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial User Copy(User source);
    }

    /// <summary>解析性别（大小写不敏感；无法解析返回 null=未指定）</summary>
    public static GenderEnum? ParseGender(string? value) => value.ParseOrNull<GenderEnum>();

    /// <summary>生成编码（默认：时间戳 + 原子递增序号）</summary>
    public string GenerateCode() => CodeGenerator.TimestampSeq();

    /// <summary>编码</summary>
    [Description("编码")]
    public string Code { get; set; } = string.Empty;

    /// <summary>昵称</summary>
    [Description("昵称")]
    public string? Nickname { get; set; }

    /// <summary>性别</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("性别")]
    public GenderEnum Gender { get; set; } = GenderEnum.UNKNOWN;

    /// <summary>最后登录时间</summary>
    [Description("最后登录时间")]
    public DateTime? LastLoginTime { get; set; }

    /// <summary>最后登录IP</summary>
    [Description("最后登录IP")]
    public string? LastLoginIp { get; set; }

    /// <summary>状态</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("状态")]
    public StatusEnum Status { get; set; } = StatusEnum.ENABLED;

    /// <summary>是否管理员</summary>
    [Description("是否管理员")]
    public bool IsAdmin { get; set; }

    /// <summary>是否初始密码</summary>
    [Description("是否初始密码")]
    public bool IsInitPwd { get; set; } = true;

    /// <summary>备注</summary>
    [Description("备注")]
    public string? Remarks { get; set; }

    /// <summary>创建时间</summary>
    [Description("创建时间")]
    public DateTime CreateTime { get; set; }

    /// <summary>更新时间</summary>
    [Description("更新时间")]
    public DateTime UpdateTime { get; set; }

    /// <summary>逻辑删除标记</summary>
    [Description("逻辑删除标记")]
    public bool Deleted { get; set; }

    /// <summary>创建人编码</summary>
    [Description("创建人编码")]
    public string? CreateByCode { get; set; }

    /// <summary>更新人编码</summary>
    [Description("更新人编码")]
    public string? UpdateByCode { get; set; }

    /// <summary>拉链：不可变业务身份（版本链分组键，永不变）</summary>
    [Description("拉链：不可变业务身份")]
    public Guid Uid { get; set; } = Guid.NewGuid();

    /// <summary>拉链：本版本生效时间</summary>
    [Description("拉链：本版本生效时间")]
    public DateTime ValidFrom { get; set; }

    /// <summary>拉链：本版本失效时间（null = 当前版本）</summary>
    [Description("拉链：本版本失效时间")]
    public DateTime? ValidTo { get; set; }

    /// <summary>性别枚举</summary>
    public enum GenderEnum
    {
        UNKNOWN,
        MALE,
        FEMALE
    }

    /// <summary>状态枚举</summary>
    public enum StatusEnum
    {
        ENABLED,
        DISABLED
    }
}
