using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.Identity.Aggregates.RoleAggregate;

/// <summary>角色成员实体</summary>
[Description("角色成员实体")]
[GenerateShape]
public partial class RoleMember : BaseEntity, ICopyable<RoleMember>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(RoleMember))]
    public RoleMember() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public RoleMember Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial RoleMember Copy(RoleMember source);
    }

    /// <summary>角色编码</summary>
    [Description("角色编码")]
    public string RoleCode { get; set; } = string.Empty;

    /// <summary>成员编码</summary>
    [Description("成员编码")]
    public string MemberCode { get; set; } = string.Empty;

    /// <summary>成员类型</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("成员类型")]
    public MemberTypeEnum MemberType { get; set; } = MemberTypeEnum.USER;

    /// <summary>成员类型枚举</summary>
    public enum MemberTypeEnum
    {
        USER,
        DEPARTMENT,
        POST
    }
}
