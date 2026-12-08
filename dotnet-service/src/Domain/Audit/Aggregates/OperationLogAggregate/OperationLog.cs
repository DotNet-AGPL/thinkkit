using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.Audit.Aggregates.OperationLogAggregate;

/// <summary>操作日志实体 - 聚合根</summary>
[Description("操作日志实体 - 聚合根")]
[GenerateShape]
public partial class OperationLog : BaseEntity, ICopyable<OperationLog>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(OperationLog))]
    public OperationLog() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public OperationLog Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial OperationLog Copy(OperationLog source);
    }

    /// <summary>操作类型</summary>
    [Description("操作类型")]
    public string? OperationType { get; set; }

    /// <summary>操作描述</summary>
    [Description("操作描述")]
    public string? OperationDesc { get; set; }

    /// <summary>目标表</summary>
    [Description("目标表")]
    public string? TargetTable { get; set; }

    /// <summary>目标记录ID</summary>
    [Description("目标记录ID")]
    public string? TargetRecordId { get; set; }

    /// <summary>目标记录名称</summary>
    [Description("目标记录名称")]
    public string? TargetRecordName { get; set; }

    /// <summary>请求方法</summary>
    [Description("请求方法")]
    public string? RequestMethod { get; set; }

    /// <summary>请求URL</summary>
    [Description("请求URL")]
    public string? RequestUrl { get; set; }

    /// <summary>请求参数</summary>
    [Description("请求参数")]
    public string? RequestParams { get; set; }

    /// <summary>请求体</summary>
    [Description("请求体")]
    public string? RequestBody { get; set; }

    /// <summary>响应码</summary>
    [Description("响应码")]
    public int? ResponseCode { get; set; }

    /// <summary>响应消息</summary>
    [Description("响应消息")]
    public string? ResponseMsg { get; set; }

    /// <summary>执行时间（毫秒）</summary>
    [Description("执行时间（毫秒）")]
    public long ExecutionTime { get; set; }

    /// <summary>IP地址</summary>
    [Description("IP地址")]
    public string? IpAddress { get; set; }

    /// <summary>登录地点</summary>
    [Description("登录地点")]
    public string? Location { get; set; }

    /// <summary>UserAgent</summary>
    [Description("UserAgent")]
    public string? UserAgent { get; set; }

    /// <summary>操作人编码</summary>
    [Description("操作人编码")]
    public string? OperatorCode { get; set; }

    /// <summary>操作人姓名</summary>
    [Description("操作人姓名")]
    public string? OperatorName { get; set; }

    /// <summary>操作人部门编码</summary>
    [Description("操作人部门编码")]
    public string? OperatorDeptCode { get; set; }

    /// <summary>操作人部门名称</summary>
    [Description("操作人部门名称")]
    public string? OperatorDeptName { get; set; }

    /// <summary>变更数量</summary>
    [Description("变更数量")]
    public int ChangeCount { get; set; }

    /// <summary>配置表名</summary>
    [Description("配置表名")]
    public string? ConfigTableName { get; set; }

    /// <summary>SQL语句</summary>
    [Description("SQL语句")]
    public string? SqlStatement { get; set; }

    /// <summary>SQL类型</summary>
    [Description("SQL类型")]
    public string? SqlType { get; set; }
}
