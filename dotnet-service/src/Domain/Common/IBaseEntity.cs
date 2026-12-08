namespace Domain.Common;

/// <summary>实体公共形状标记（约束 IRepository 的泛型类型；BaseEntity 与 User 均实现）</summary>
public interface IBaseEntity
{
    /// <summary>主键ID</summary>
    long Id { get; set; }

    /// <summary>编码</summary>
    string Code { get; set; }

    /// <summary>创建时间</summary>
    DateTime CreateTime { get; set; }

    /// <summary>更新时间</summary>
    DateTime UpdateTime { get; set; }

    /// <summary>逻辑删除标记</summary>
    bool Deleted { get; set; }

    /// <summary>创建人编码</summary>
    string? CreateByCode { get; set; }

    /// <summary>更新人编码</summary>
    string? UpdateByCode { get; set; }

    /// <summary>拉链：不可变业务身份（版本链分组键，永不变）</summary>
    Guid Uid { get; set; }

    /// <summary>拉链：本版本生效时间</summary>
    DateTime ValidFrom { get; set; }

    /// <summary>拉链：本版本失效时间（null = 当前版本）</summary>
    DateTime? ValidTo { get; set; }

    /// <summary>生成编码（各实体可覆写以自定义规则；新增时若为空由仓储自动填充）</summary>
    string GenerateCode();
}