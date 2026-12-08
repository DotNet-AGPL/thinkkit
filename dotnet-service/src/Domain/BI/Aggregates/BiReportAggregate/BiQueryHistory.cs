using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json.Serialization;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI查询历史实体</summary>
[Description("BI查询历史实体")]
[GenerateShape]
public partial class BiQueryHistory : BaseEntity, ICopyable<BiQueryHistory>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(BiQueryHistory))]
    public BiQueryHistory() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public BiQueryHistory Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial BiQueryHistory Copy(BiQueryHistory source);
    }

    /// <summary>解析导出格式（大小写不敏感；缺省 <see cref="ExportFormatEnum.EXCEL"/>）</summary>
    public static ExportFormatEnum ParseExportFormat(string? format)
        => format.ParseOrNull<ExportFormatEnum>() ?? ExportFormatEnum.EXCEL;

    /// <summary>报表编码</summary>
    [Description("报表编码")]
    public string? ReportCode { get; set; }

    /// <summary>报表名称</summary>
    [Description("报表名称")]
    public string? ReportName { get; set; }

    /// <summary>数据表名</summary>
    [Description("数据表名")]
    public string? DataTableName { get; set; }

    /// <summary>表名</summary>
    [Description("表名")]
    public string? TableName { get; set; }

    /// <summary>查询用户编码</summary>
    [Description("查询用户编码")]
    public string? QueryUserCode { get; set; }

    /// <summary>查询用户名</summary>
    [Description("查询用户名")]
    public string? QueryUserName { get; set; }

    /// <summary>查询部门编码</summary>
    [Description("查询部门编码")]
    public string? QueryDeptCode { get; set; }

    /// <summary>查询部门名称</summary>
    [Description("查询部门名称")]
    public string? QueryDeptName { get; set; }

    /// <summary>查询参数</summary>
    [Description("查询参数")]
    public string? QueryParams { get; set; }

    /// <summary>查询SQL</summary>
    [Description("查询SQL")]
    public string? QuerySql { get; set; }

    /// <summary>开始时间</summary>
    [Description("开始时间")]
    public DateTime? StartTime { get; set; }

    /// <summary>结束时间</summary>
    [Description("结束时间")]
    public DateTime? EndTime { get; set; }

    /// <summary>执行时间（毫秒）</summary>
    [Description("执行时间（毫秒）")]
    public int ExecutionTime { get; set; }

    /// <summary>查询结果</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("查询结果")]
    public QueryResultEnum QueryResult { get; set; } = QueryResultEnum.SUCCESS;

    /// <summary>结果行数</summary>
    [Description("结果行数")]
    public int ResultCount { get; set; }

    /// <summary>错误信息</summary>
    [Description("错误信息")]
    public string? ErrorMessage { get; set; }

    /// <summary>是否导出</summary>
    [Description("是否导出")]
    public bool IsExport { get; set; }

    /// <summary>导出格式</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("导出格式")]
    public ExportFormatEnum ExportFormat { get; set; } = ExportFormatEnum.EXCEL;

    /// <summary>导出行数</summary>
    [Description("导出行数")]
    public int ExportRows { get; set; }

    /// <summary>导出时间</summary>
    [Description("导出时间")]
    public DateTime? ExportTime { get; set; }

    /// <summary>客户端IP</summary>
    [Description("客户端IP")]
    public string? ClientIp { get; set; }

    /// <summary>UserAgent</summary>
    [Description("UserAgent")]
    public string? UserAgent { get; set; }

    /// <summary>查询结果枚举</summary>
    public enum QueryResultEnum
    {
        SUCCESS,
        FAILED,
        TIMEOUT
    }

    /// <summary>导出格式枚举</summary>
    public enum ExportFormatEnum
    {
        EXCEL,
        CSV,
        PDF
    }
}
