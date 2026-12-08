using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;

namespace Domain.Common;

/// <summary>实体基类</summary>
[Description("实体基类")]
public abstract class BaseEntity : IBaseEntity
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(BaseEntity))]
    public BaseEntity() { }

    /// <summary>主键ID</summary>
    [Description("主键ID")]
    public long Id { get; set; }

    /// <summary>编码</summary>
    [Description("编码")]
    public string Code { get; set; } = string.Empty;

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

    /// <summary>备注</summary>
    [Description("备注")]
    public string? Remark { get; set; }

    /// <summary>生成编码（默认：时间戳 + 原子递增序号；可覆写）</summary>
    public virtual string GenerateCode() => CodeGenerator.TimestampSeq();
}
