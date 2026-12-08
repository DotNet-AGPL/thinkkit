using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Audit.Aggregates.OperationLogAggregate;

/// <summary>操作日志详情实体</summary>
[Description("操作日志详情实体")]
[GenerateShape]
public partial class OperationLogDetail : BaseEntity, ICopyable<OperationLogDetail>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(OperationLogDetail))]
    public OperationLogDetail() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public OperationLogDetail Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial OperationLogDetail Copy(OperationLogDetail source);
    }

    /// <summary>操作日志ID</summary>
    [Description("操作日志ID")]
    public long OperationLogId { get; set; }

    /// <summary>表名</summary>
    [Description("表名")]
    public string? TableName { get; set; }

    /// <summary>记录ID</summary>
    [Description("记录ID")]
    public string? RecordId { get; set; }

    /// <summary>字段名称</summary>
    [Description("字段名称")]
    public string? FieldName { get; set; }

    /// <summary>字段描述</summary>
    [Description("字段描述")]
    public string? FieldDesc { get; set; }

    /// <summary>旧值</summary>
    [Description("旧值")]
    public string? OldValue { get; set; }

    /// <summary>新值</summary>
    [Description("新值")]
    public string? NewValue { get; set; }

    /// <summary>变更类型：1-新增，2-修改，3-删除</summary>
    [Description("变更类型：1-新增，2-修改，3-删除")]
    public int ChangeType { get; set; }

    /// <summary>列名</summary>
    [Description("列名")]
    public string? ColumnName { get; set; }

    /// <summary>显示名称</summary>
    [Description("显示名称")]
    public string? DisplayName { get; set; }

    /// <summary>旧值显示</summary>
    [Description("旧值显示")]
    public string? OldValueDisplay { get; set; }

    /// <summary>新值显示</summary>
    [Description("新值显示")]
    public string? NewValueDisplay { get; set; }
}
