using Domain.BI.Aggregates.BiReportAggregate;
using PolyType;

namespace Application.BI.BiReports.Dto;

/// <summary>BI报表查看页 - 入参 DTO</summary>
[GenerateShape]
public partial class BiReportViewDto
{
    /// <summary>报表执行请求</summary>
    [GenerateShape]
    public partial class ExecuteDto
    {
        /// <summary>报表编码</summary>
        public string? Code { get; set; }

        /// <summary>查询参数</summary>
        public Dictionary<string, object?>? Params { get; set; }

        /// <summary>动态排序条件</summary>
        public List<SortDto>? SortConfigs { get; set; }

        /// <summary>动态筛选条件</summary>
        public List<BiReportFilterConfig>? FilterConfigs { get; set; }

        /// <summary>页码</summary>
        public int? PageNum { get; set; }

        /// <summary>每页条数</summary>
        public int? PageSize { get; set; }

        /// <summary>是否预览（预览不累加查看次数、不更新最后查询时间）</summary>
        public bool? Preview { get; set; }

        /// <summary>是否导出</summary>
        public bool? IsExport { get; set; }

        /// <summary>导出格式</summary>
        public string? ExportFormat { get; set; }

        /// <summary>排序条件配置（执行请求专用）</summary>
        [GenerateShape]
        public partial class SortDto
        {
            public string? FieldName { get; set; }
            public string? FieldAlias { get; set; }
            public string? OrderDirection { get; set; }
            public int? Priority { get; set; }
            public bool? NullsLast { get; set; }

            public string ToOrderByClause()
            {
                if (string.IsNullOrEmpty(FieldName))
                    return string.Empty;

                var column = !string.IsNullOrEmpty(FieldAlias) ? FieldAlias : FieldName;
                var direction = string.Equals(OrderDirection, "DESC", StringComparison.OrdinalIgnoreCase) ? "DESC" : "ASC";
                var clause = $"{column} {direction}";
                if (NullsLast == true)
                    clause += direction == "ASC" ? " NULLS LAST" : " NULLS FIRST";
                return clause;
            }
        }
    }
}
