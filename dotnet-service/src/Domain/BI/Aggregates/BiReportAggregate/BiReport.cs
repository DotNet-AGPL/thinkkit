using System.ComponentModel;
using System.Diagnostics.CodeAnalysis;
using System.Text.Json;
using System.Text.Json.Serialization;
using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI报表实体 - 聚合根</summary>
[Description("BI报表实体 - 聚合根")]
[GenerateShape]
public partial class BiReport : BaseEntity, ICopyable<BiReport>
{
    [DynamicDependency(DynamicallyAccessedMemberTypes.All, typeof(BiReport))]
    public BiReport() { }

    /// <summary>版本化：生成同型副本（关旧开新用；非反射，AOT 安全）</summary>
    public BiReport Copy() => CopyMapper.Copy(this);

    /// <summary>版本化克隆映射（UseDeepCloning=true：同类型也真克隆）</summary>
    [Mapper(UseDeepCloning = true)]
    private static partial class CopyMapper
    {
        public static partial BiReport Copy(BiReport source);
    }

    /// <summary>解析报表类型（大小写不敏感；缺省 <see cref="ReportTypeEnum.TABLE"/>）</summary>
    public static ReportTypeEnum ParseReportType(string? value)
        => value.ParseOrNull<ReportTypeEnum>() ?? ReportTypeEnum.TABLE;

    /// <summary>报表配置 JSON（字段 / 关联 / 筛选 / 参数）的统一序列化选项</summary>
    public static readonly JsonSerializerOptions ConfigJsonOptions = new(JsonSerializerDefaults.Web);

    /// <summary>解析以 JSON 数组存储的报表配置；空值或格式错误返回 null</summary>
    public static List<T>? ParseConfigList<T>(string? json)
    {
        if (string.IsNullOrWhiteSpace(json))
            return null;

        try
        {
            return JsonSerializer.Deserialize<List<T>>(json, ConfigJsonOptions);
        }
        catch
        {
            return null;
        }
    }

    /// <summary>解析状态（大小写不敏感；缺省 <see cref="StatusEnum.ENABLED"/>）</summary>
    public static StatusEnum ParseStatus(string? value)
        => value.ParseOrNull<StatusEnum>() ?? StatusEnum.ENABLED;

    /// <summary>报表名称</summary>
    [Description("报表名称")]
    public string ReportName { get; set; } = string.Empty;

    /// <summary>报表类型</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("报表类型")]
    public ReportTypeEnum ReportType { get; set; } = ReportTypeEnum.TABLE;

    /// <summary>报表图标</summary>
    [Description("报表图标")]
    public string? ReportIcon { get; set; }

    /// <summary>报表描述</summary>
    [Description("报表描述")]
    public string? Description { get; set; }

    /// <summary>数据表名</summary>
    [Description("数据表名")]
    public string? DataTableName { get; set; }

    /// <summary>菜单编码</summary>
    [Description("菜单编码")]
    public string? MenuCode { get; set; }

    /// <summary>表名</summary>
    [Description("表名")]
    public string? TableName { get; set; }

    /// <summary>查询SQL</summary>
    [Description("查询SQL")]
    public string? QuerySql { get; set; }

    /// <summary>查询字段</summary>
    [Description("查询字段")]
    public string? QueryFields { get; set; }

    /// <summary>查询关联</summary>
    [Description("查询关联")]
    public string? QueryJoins { get; set; }

    /// <summary>查询条件</summary>
    [Description("查询条件")]
    public string? QueryWhere { get; set; }

    /// <summary>分组字段</summary>
    [Description("分组字段")]
    public string? QueryGroupBy { get; set; }

    /// <summary>分组条件</summary>
    [Description("分组条件")]
    public string? QueryHaving { get; set; }

    /// <summary>排序字段</summary>
    [Description("排序字段")]
    public string? QueryOrderBy { get; set; }

    /// <summary>查询参数</summary>
    [Description("查询参数")]
    public string? QueryParams { get; set; }

    /// <summary>查询超时时间</summary>
    [Description("查询超时时间")]
    public int QueryTimeout { get; set; } = 30;

    /// <summary>是否启用缓存</summary>
    [Description("是否启用缓存")]
    public bool CacheEnabled { get; set; }

    /// <summary>缓存时长（秒）</summary>
    [Description("缓存时长（秒）")]
    public int CacheDuration { get; set; }

    /// <summary>显示配置</summary>
    [Description("显示配置")]
    public string? DisplayConfig { get; set; }

    /// <summary>筛选配置</summary>
    [Description("筛选配置")]
    public string? FilterConfig { get; set; }

    /// <summary>是否启用分页</summary>
    [Description("是否启用分页")]
    public bool PaginationEnabled { get; set; } = true;

    /// <summary>每页大小</summary>
    [Description("每页大小")]
    public int PageSize { get; set; } = 20;

    /// <summary>最大每页大小</summary>
    [Description("最大每页大小")]
    public int MaxPageSize { get; set; } = 500;

    /// <summary>是否启用导出</summary>
    [Description("是否启用导出")]
    public bool ExportEnabled { get; set; }

    /// <summary>导出格式</summary>
    [Description("导出格式")]
    public string? ExportFormats { get; set; }

    /// <summary>导出最大行数</summary>
    [Description("导出最大行数")]
    public int ExportMaxRows { get; set; } = 10000;

    /// <summary>排序</summary>
    [Description("排序")]
    public int Sort { get; set; }

    /// <summary>状态</summary>
    [JsonConverter(typeof(JsonStringEnumConverter))]
    [Description("状态")]
    public StatusEnum Status { get; set; } = StatusEnum.ENABLED;

    /// <summary>报表类型枚举</summary>
    public enum ReportTypeEnum
    {
        TABLE,
        CHART,
        CARD,
        MIXED
    }

    /// <summary>状态枚举</summary>
    public enum StatusEnum
    {
        ENABLED,
        DISABLED
    }
}
