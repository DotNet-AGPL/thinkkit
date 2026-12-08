using PolyType;

namespace Application.BI.BiReports.Dto;

/// <summary>BI报表管理页 - 入参 DTO</summary>
[GenerateShape]
public partial class BiReportManageDto
{
    /// <summary>报表创建/更新请求</summary>
    [GenerateShape]
    public partial class SaveDto
    {
        public string? Code { get; set; }
        public string ReportName { get; set; } = string.Empty;
        public string? ReportType { get; set; }
        public string? ReportIcon { get; set; }
        public string? Description { get; set; }
        public string? DataTableName { get; set; }
        public string? TableName { get; set; }
        public string? QuerySql { get; set; }
        public string? QueryFields { get; set; }
        public string? QueryJoins { get; set; }
        public string? QueryWhere { get; set; }
        public string? QueryGroupBy { get; set; }
        public string? QueryHaving { get; set; }
        public string? QueryOrderBy { get; set; }
        public string? QueryParams { get; set; }
        public int? QueryTimeout { get; set; }
        public bool? CacheEnabled { get; set; }
        public int? CacheDuration { get; set; }
        public string? DisplayConfig { get; set; }
        public string? FilterConfig { get; set; }
        public bool? PaginationEnabled { get; set; }
        public int? PageSize { get; set; }
        public int? MaxPageSize { get; set; }
        public bool? ExportEnabled { get; set; }
        public string? ExportFormats { get; set; }
        public int? ExportMaxRows { get; set; }
        public int? Sort { get; set; }
        public string? Status { get; set; }
    }
}
