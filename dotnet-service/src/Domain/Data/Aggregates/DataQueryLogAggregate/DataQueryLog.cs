using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using Domain.Common;
using PolyType;
using Riok.Mapperly.Abstractions;

namespace Domain.Data.Aggregates.DataQueryLogAggregate;

/// <summary>
/// 数据管理执行日志（只增不改）。
/// <para>记录每一次 SQL 操作台执行：谁、什么 SQL、语句类型、目标表、影响行数、耗时、成败。</para>
/// <para>写操作与日志在同一事务提交；执行失败时事务回滚后再补一条失败日志。</para>
/// </summary>
[Description("数据管理执行日志")]
[GenerateShape]
public partial class DataQueryLog : BaseEntity, ICopyable<DataQueryLog>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(DataQueryLog))]
    public DataQueryLog() { }

    /// <summary>版本化：生成同型副本</summary>
    public DataQueryLog Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial DataQueryLog Copy(DataQueryLog source);
    }

    /// <summary>操作人编码</summary>
    [Description("操作人编码")]
    public string? OperatorCode { get; set; }

    /// <summary>操作人姓名</summary>
    [Description("操作人姓名")]
    public string? OperatorName { get; set; }

    /// <summary>SQL 语句（超长截断）</summary>
    [Description("SQL 语句")]
    public string? SqlText { get; set; }

    /// <summary>语句类型：SELECT / WITH / INSERT / UPDATE / DELETE</summary>
    [Description("语句类型")]
    public string? StatementType { get; set; }

    /// <summary>目标表（首个识别到的表名）</summary>
    [Description("目标表")]
    public string? TargetTable { get; set; }

    /// <summary>影响行数（查询为返回行数）</summary>
    [Description("影响行数")]
    public int AffectedRows { get; set; }

    /// <summary>耗时（毫秒）</summary>
    [Description("耗时（毫秒）")]
    public long DurationMs { get; set; }

    /// <summary>是否成功</summary>
    [Description("是否成功")]
    public bool Success { get; set; }

    /// <summary>失败原因</summary>
    [Description("失败原因")]
    public string? ErrorMessage { get; set; }

    /// <summary>客户端 IP</summary>
    [Description("客户端 IP")]
    public string? IpAddress { get; set; }

    /// <summary>是否命中拉链（SCD2）表</summary>
    [Description("是否命中拉链（SCD2）表")]
    public bool IsScd2Table { get; set; }
}
