using Riok.Mapperly.Abstractions;
using BiReportEntity = Domain.BI.Aggregates.BiReportAggregate.BiReport;
using PolyType;

namespace Application.BI.BiReports.Vo;

/// <summary>BI报表查看页 - 视图对象</summary>
[GenerateShape]
public partial class BiReportViewVo
{
    /// <summary>报表详情</summary>
    [GenerateShape]
    public partial class ReportVo
    {
        public long? TenantId { get; set; }
        public string Code { get; set; } = string.Empty;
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
        public bool CacheEnabled { get; set; }
        public int? CacheDuration { get; set; }
        public string? DisplayConfig { get; set; }
        public string? FilterConfig { get; set; }
        public bool PaginationEnabled { get; set; }
        public int? PageSize { get; set; }
        public int? MaxPageSize { get; set; }
        public bool ExportEnabled { get; set; }
        public string? ExportFormats { get; set; }
        public int? ExportMaxRows { get; set; }
        public long? ViewCount { get; set; }
        public DateTime? LastViewTime { get; set; }
        public int Sort { get; set; }
        public string? Status { get; set; }
        public DateTime? CreateTime { get; set; }
        public DateTime? UpdateTime { get; set; }
        public string? CreateByCode { get; set; }
        public string? UpdateByCode { get; set; }

        /// <summary>由报表实体构建；<paramref name="viewCount"/>/<paramref name="lastViewTime"/> 由调用方按流水聚合传入</summary>
        public static ReportVo From(BiReportEntity r, long viewCount, DateTime? lastViewTime)
            => Mapper.Map(r, viewCount, lastViewTime);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapperIgnoreTarget(nameof(ReportVo.TenantId))]
            [MapProperty(nameof(BiReportEntity.ReportType), nameof(ReportVo.ReportType), Use = nameof(ReportTypeToString))]
            [MapProperty(nameof(BiReportEntity.Status), nameof(ReportVo.Status), Use = nameof(StatusToString))]
            public static partial ReportVo Map(BiReportEntity r, long viewCount, DateTime? lastViewTime);

            private static string ReportTypeToString(BiReportEntity.ReportTypeEnum value) => value.ToString();

            private static string StatusToString(BiReportEntity.StatusEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>BI报表执行结果</summary>
    [GenerateShape]
    public partial class ExecuteResultVo
    {
        public string? Code { get; set; }
        public string? ReportName { get; set; }
        public List<Dictionary<string, object?>> Data { get; set; } = new();
        public List<ColumnVo> Columns { get; set; } = new();
        public long Total { get; set; }
        public int PageNum { get; set; }
        public int PageSize { get; set; }
        public long ExecutionTime { get; set; }
        public bool FromCache { get; set; }

        /// <summary>列信息</summary>
        [GenerateShape]
        public partial class ColumnVo
        {
            public string? ColumnName { get; set; }
            public string? DisplayName { get; set; }
            public string? DataType { get; set; }
            public int? DisplayOrder { get; set; }
            public bool? IsDisplay { get; set; }
            public string? DictType { get; set; }
        }
    }
}
