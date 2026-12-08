using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Audit.Aggregates.OperationConfigAggregate;

/// <summary>操作配置实体 - 聚合根</summary>
[Description("操作配置实体 - 聚合根")]
[GenerateShape]
public partial class OperationConfig : BaseEntity, ICopyable<OperationConfig>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(OperationConfig))]
    public OperationConfig() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public OperationConfig Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial OperationConfig Copy(OperationConfig source);
    }

    /// <summary>表名</summary>
    [Description("表名")]
    public string TableName { get; set; } = string.Empty;

    /// <summary>表注释</summary>
    [Description("表注释")]
    public string? TableComment { get; set; }

    /// <summary>实体类名</summary>
    [Description("实体类名")]
    public string? EntityClass { get; set; }

    /// <summary>是否启用拦截</summary>
    [Description("是否启用拦截")]
    public bool InterceptEnabled { get; set; }

    /// <summary>拦截操作</summary>
    [Description("拦截操作")]
    public string? InterceptOperations { get; set; }

    /// <summary>主键列名</summary>
    [Description("主键列名")]
    public string? PkColumn { get; set; }

    /// <summary>主键类型</summary>
    [Description("主键类型")]
    public string? PkType { get; set; }

    /// <summary>业务键列名</summary>
    [Description("业务键列名")]
    public string? BizKeyColumn { get; set; }

    /// <summary>业务键名称</summary>
    [Description("业务键名称")]
    public string? BizKeyName { get; set; }

    /// <summary>忽略列</summary>
    [Description("忽略列")]
    public string? IgnoreColumns { get; set; }

    /// <summary>敏感列</summary>
    [Description("敏感列")]
    public string? SensitiveColumns { get; set; }

    /// <summary>扩展配置</summary>
    [Description("扩展配置")]
    public string? ExtConfig { get; set; }

    /// <summary>表排序</summary>
    [Description("表排序")]
    public int TableSort { get; set; }
}
