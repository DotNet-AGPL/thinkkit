using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.Identity.Aggregates.RoleAggregate;

/// <summary>角色实体 - 聚合根</summary>
[Description("角色实体 - 聚合根")]
[GenerateShape]
public partial class Role : BaseEntity, ICopyable<Role>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(Role))]
    public Role() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public Role Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial Role Copy(Role source);
    }

    /// <summary>角色名称</summary>
    [Description("角色名称")]
    public string Name { get; set; } = string.Empty;

    /// <summary>角色描述</summary>
    [Description("角色描述")]
    public string? Description { get; set; }

    /// <summary>状态</summary>
    [Description("状态")]
    public bool Status { get; set; } = true;

    /// <summary>排序</summary>
    [Description("排序")]
    public int Sort { get; set; }

    /// <summary>首页菜单编码</summary>
    [Description("首页菜单编码")]
    public string? HomeMenuCode { get; set; }
}
