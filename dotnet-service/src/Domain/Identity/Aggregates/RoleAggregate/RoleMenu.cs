using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.Identity.Aggregates.RoleAggregate;

/// <summary>角色菜单实体</summary>
[Description("角色菜单实体")]
[GenerateShape]
public partial class RoleMenu : BaseEntity, ICopyable<RoleMenu>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(RoleMenu))]
    public RoleMenu() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public RoleMenu Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial RoleMenu Copy(RoleMenu source);
    }

    /// <summary>角色编码</summary>
    [Description("角色编码")]
    public string RoleCode { get; set; } = string.Empty;

    /// <summary>菜单编码</summary>
    [Description("菜单编码")]
    public string MenuCode { get; set; } = string.Empty;
}
