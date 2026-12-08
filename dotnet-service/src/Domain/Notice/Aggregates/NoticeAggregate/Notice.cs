using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Notice.Aggregates.NoticeAggregate;

/// <summary>系统公告实体 - 聚合根</summary>
[Description("系统公告实体 - 聚合根")]
[GenerateShape]
public partial class Notice : BaseEntity, ICopyable<Notice>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(Notice))]
    public Notice() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public Notice Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial Notice Copy(Notice source);
    }

    /// <summary>标题</summary>
    [Description("标题")]
    public string Title { get; set; } = string.Empty;

    /// <summary>正文</summary>
    [Description("正文")]
    public string? Content { get; set; }

    /// <summary>公告类型</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("公告类型")]
    public NoticeTypeEnum NoticeType { get; set; } = NoticeTypeEnum.NOTICE;

    /// <summary>级别</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("级别")]
    public LevelEnum Level { get; set; } = LevelEnum.NORMAL;

    /// <summary>是否置顶</summary>
    [Description("是否置顶")]
    public bool IsTop { get; set; }

    /// <summary>排序</summary>
    [Description("排序")]
    public int Sort { get; set; }

    /// <summary>是否启用</summary>
    [Description("是否启用")]
    public bool Status { get; set; } = true;

    /// <summary>发布时间（为空表示立即）</summary>
    [Description("发布时间")]
    public DateTime? PublishTime { get; set; }

    /// <summary>过期时间（为空表示永久）</summary>
    [Description("过期时间")]
    public DateTime? ExpireTime { get; set; }

    /// <summary>解析公告类型（缺省 <see cref="NoticeTypeEnum.NOTICE"/>；大小写不敏感）</summary>
    public static NoticeTypeEnum ParseType(string? value)
        => value.ParseOrNull<NoticeTypeEnum>() ?? NoticeTypeEnum.NOTICE;

    /// <summary>解析级别（缺省 <see cref="LevelEnum.NORMAL"/>；大小写不敏感）</summary>
    public static LevelEnum ParseLevel(string? value)
        => value.ParseOrNull<LevelEnum>() ?? LevelEnum.NORMAL;

    /// <summary>公告类型枚举</summary>
    public enum NoticeTypeEnum
    {
        NOTICE,
        ANNOUNCEMENT,
        MAINTENANCE,
        URGENT
    }

    /// <summary>级别枚举</summary>
    public enum LevelEnum
    {
        NORMAL,
        IMPORTANT
    }
}
