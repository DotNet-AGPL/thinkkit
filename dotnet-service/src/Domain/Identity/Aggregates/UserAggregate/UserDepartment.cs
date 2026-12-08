using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Identity.Aggregates.UserAggregate;

/// <summary>用户部门关联实体</summary>
[Description("用户部门关联实体")]
[GenerateShape]
public partial class UserDepartment : BaseEntity, ICopyable<UserDepartment>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(UserDepartment))]
    public UserDepartment() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public UserDepartment Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial UserDepartment Copy(UserDepartment source);
    }

    /// <summary>用户编码</summary>
    [Description("用户编码")]
    public string UserCode { get; set; } = string.Empty;

    /// <summary>部门编码</summary>
    [Description("部门编码")]
    public string DeptCode { get; set; } = string.Empty;

    /// <summary>组织编码</summary>
    [Description("组织编码")]
    public string? OrgCode { get; set; }

    /// <summary>岗位编码</summary>
    [Description("岗位编码")]
    public string? PostCode { get; set; }

    /// <summary>是否主部门</summary>
    [Description("是否主部门")]
    public bool IsMain { get; set; }

    /// <summary>岗位名称</summary>
    [Description("岗位名称")]
    public string? PostName { get; set; }

    /// <summary>直属上级编码（该部门维度，上级的用户编码）</summary>
    [Description("直属上级编码")]
    public string? DirectSuperiorCode { get; set; }

    /// <summary>排序</summary>
    [Description("排序")]
    public int Sort { get; set; }
}
