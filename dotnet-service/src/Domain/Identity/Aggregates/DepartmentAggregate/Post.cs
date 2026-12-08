using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Identity.Aggregates.DepartmentAggregate;

/// <summary>岗位实体</summary>
[Description("岗位实体")]
[GenerateShape]
public partial class Post : BaseEntity, ICopyable<Post>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(Post))]
    public Post() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public Post Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial Post Copy(Post source);
    }

    /// <summary>部门编码</summary>
    [Description("部门编码")]
    public string DeptCode { get; set; } = string.Empty;

    /// <summary>岗位名称</summary>
    [Description("岗位名称")]
    public string Name { get; set; } = string.Empty;

    /// <summary>岗位分类</summary>
    [Description("岗位分类")]
    public string? Category { get; set; }

    /// <summary>岗位等级</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("岗位等级")]
    public LevelEnum Level { get; set; } = LevelEnum.JUNIOR;

    /// <summary>排序</summary>
    [Description("排序")]
    public int Sort { get; set; }

    /// <summary>状态</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("状态")]
    public StatusEnum Status { get; set; } = StatusEnum.ENABLED;

    /// <summary>解析岗位等级（大小写不敏感；无法解析返回 <c>null</c> = 未指定）</summary>
    public static LevelEnum? ParseLevel(string? value) => value.ParseOrNull<LevelEnum>();

    /// <summary>解析岗位状态（大小写不敏感；无法解析返回 <c>null</c> = 未指定）</summary>
    public static StatusEnum? ParseStatus(string? value) => value.ParseOrNull<StatusEnum>();

    /// <summary>岗位等级枚举</summary>
    public enum LevelEnum
    {
        JUNIOR,
        MIDDLE,
        SENIOR,
        EXPERT,
        MASTER
    }

    /// <summary>状态枚举</summary>
    public enum StatusEnum
    {
        ENABLED,
        DISABLED
    }
}
