using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Permission.Aggregates.EntityMetaAggregate;

/// <summary>实体元数据实体 - 聚合根</summary>
[Description("实体元数据实体 - 聚合根")]
[GenerateShape]
public partial class EntityMeta : BaseEntity, ICopyable<EntityMeta>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(EntityMeta))]
    public EntityMeta() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public EntityMeta Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial EntityMeta Copy(EntityMeta source);
    }

    /// <summary>从实体类名派生模块名（类名按 '.' 分段取第 3 段；不足则空串）</summary>
    public static string GetModuleName(string? entityClass)    {
        if (string.IsNullOrEmpty(entityClass))
            return string.Empty;
        var parts = entityClass.Split('.');
        return parts.Length >= 3 ? parts[2] : string.Empty;
    }

    /// <summary>实体类名</summary>
    [Description("实体类名")]
    public string? EntityClass { get; set; }

    /// <summary>实体名称</summary>
    [Description("实体名称")]
    public string? EntityName { get; set; }

    /// <summary>实体描述</summary>
    [Description("实体描述")]
    public string? EntityDesc { get; set; }

    /// <summary>表名</summary>
    [Description("表名")]
    public string? TableName { get; set; }

    /// <summary>字段名</summary>
    [Description("字段名")]
    public string? FieldName { get; set; }

    /// <summary>字段描述</summary>
    [Description("字段描述")]
    public string? FieldDesc { get; set; }

    /// <summary>字段类型</summary>
    [Description("字段类型")]
    public string? FieldType { get; set; }

    /// <summary>列名</summary>
    [Description("列名")]
    public string? ColumnName { get; set; }

    /// <summary>是否主键</summary>
    [Description("是否主键")]
    public bool IsPrimaryKey { get; set; }

    /// <summary>是否逻辑删除</summary>
    [Description("是否逻辑删除")]
    public bool IsLogicDelete { get; set; }

    /// <summary>填充策略</summary>
    [Description("填充策略")]
    public string? FillStrategy { get; set; }
}
