using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.Identity.Aggregates.DepartmentAggregate;

/// <summary>部门实体 - 聚合根</summary>
[Description("部门实体 - 聚合根")]
[GenerateShape]
public partial class Department : BaseEntity, ICopyable<Department>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(Department))]
    public Department() { }

    /// <summary>版本化：生成同型副本（关旧开新用；Mapperly 源生成深克隆）</summary>
    public Department Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial Department Copy(Department source);
    }

    /// <summary>部门名称</summary>
    [Description("部门名称")]
    public string Name { get; set; } = string.Empty;

    /// <summary>父级编码</summary>
    [Description("父级编码")]
    public string? ParentCode { get; set; }

    /// <summary>祖级路径（编码路径，不含自身）</summary>
    [Description("祖级路径（编码路径，不含自身）")]
    public string? Ancestors { get; set; }

    /// <summary>是否主组织</summary>
    [Description("是否主组织")]
    public bool IsMasterOrg { get; set; }

    /// <summary>组织类型</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("组织类型")]
    public OrgTypeEnum OrgType { get; set; } = OrgTypeEnum.DEPARTMENT;

    /// <summary>负责人编码</summary>
    [Description("负责人编码")]
    public string? LeaderCode { get; set; }

    /// <summary>负责人姓名</summary>
    [Description("负责人姓名")]
    public string? LeaderName { get; set; }

    /// <summary>联系电话</summary>
    [Description("联系电话")]
    public string? Phone { get; set; }

    /// <summary>邮箱</summary>
    [Description("邮箱")]
    public string? Email { get; set; }

    /// <summary>地址</summary>
    [Description("地址")]
    public string? Address { get; set; }

    /// <summary>状态</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("状态")]
    public StatusEnum Status { get; set; } = StatusEnum.ENABLED;

    /// <summary>排序</summary>
    [Description("排序")]
    public int Sort { get; set; }

    /// <summary>变更父级（校验：不可将自己设为父级；派生祖级路径）</summary>
    public void ChangeParent(Department? newParent)
    {
        if (newParent is not null && newParent.Code == Code)
            throw new BusinessException(400, "不能将自己设为父部门");

        ParentCode = newParent?.Code ?? string.Empty;
        Ancestors = newParent is null ? string.Empty : newParent.Ancestors + "," + newParent.Code;
    }

    /// <summary>设置状态（不变量：主组织不可禁用）</summary>
    public void SetStatus(StatusEnum status)
    {
        if (status == StatusEnum.DISABLED && IsMasterOrg)
            throw new BusinessException(400, "主组织不能禁用");

        Status = status;
    }

    /// <summary>解析组织类型（大小写不敏感；无法解析返回 <c>null</c> = 未指定）</summary>
    public static OrgTypeEnum? ParseOrgType(string? value) => value.ParseOrNull<OrgTypeEnum>();

    /// <summary>解析状态（大小写不敏感；无法解析返回 <c>null</c> = 未指定）</summary>
    public static StatusEnum? ParseStatus(string? value) => value.ParseOrNull<StatusEnum>();

    /// <summary>删除前校验（不变量：主组织不可删除）</summary>
    public void EnsureDeletable()
    {
        if (IsMasterOrg)
            throw new BusinessException(400, "主组织不能删除");
    }

    /// <summary>组织类型枚举</summary>
    public enum OrgTypeEnum
    {
        COMPANY,
        DEPARTMENT,
        GROUP,
        OTHER
    }

    /// <summary>状态枚举</summary>
    public enum StatusEnum
    {
        ENABLED,
        DISABLED
    }
}
