using Domain.Common;
using Riok.Mapperly.Abstractions;
using PolyType;
using BiQueryHistoryEntity = Domain.BI.Aggregates.BiReportAggregate.BiQueryHistory;

namespace Application.BI.BiReports.Vo;

/// <summary>BI报表查看记录 - 视图对象</summary>
[GenerateShape]
public partial class BiReportHistoryVo
{
    /// <summary>查看/导出流水（列表项）</summary>
    [GenerateShape]
    public partial class LogVo
    {
        public long Id { get; set; }
        public DateTime? StartTime { get; set; }
        public DateTime? EndTime { get; set; }
        public string? QueryUserCode { get; set; }
        public string? QueryUserName { get; set; }
        public string? QueryParams { get; set; }
        public int ResultCount { get; set; }
        public int ExecutionTime { get; set; }
        public string? QueryResult { get; set; }
        public string? ErrorMessage { get; set; }
        public bool IsExport { get; set; }
        public string? ExportFormat { get; set; }
        public int ExportRows { get; set; }
        public string? ClientIp { get; set; }
        public string? UserAgent { get; set; }

        public static LogVo From(BiQueryHistoryEntity h) => Mapper.Map(h);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapProperty(nameof(BiQueryHistoryEntity.QueryResult), nameof(LogVo.QueryResult), Use = nameof(QueryResultToString))]
            [MapProperty(nameof(BiQueryHistoryEntity.ExportFormat), nameof(LogVo.ExportFormat), Use = nameof(ExportFormatToString))]
            public static partial LogVo Map(BiQueryHistoryEntity h);

            private static string QueryResultToString(BiQueryHistoryEntity.QueryResultEnum value) => value.ToString();

            private static string ExportFormatToString(BiQueryHistoryEntity.ExportFormatEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>查看记录分页结果</summary>
    [GenerateShape]
    public partial class PageVo
    {
        public List<LogVo> Records { get; set; } = new();
        public long Total { get; set; }
        public int Size { get; set; }
        public int Current { get; set; }

        public static PageVo Project(PageResult<BiQueryHistoryEntity> page)
        {
            return new PageVo
            {
                Records = page.Records.Select(LogVo.From).ToList(),
                Total = page.Total,
                Size = page.Size,
                Current = page.Current
            };
        }
    }
}
