using System.Text.Json;
using Microsoft.EntityFrameworkCore;
using Application.BI.BiReports.Dto;
using Application.BI.BiReports.Vo;
using Domain.BI.Aggregates.BiReportAggregate;
using Domain.Common;
using Domain.Permission.Aggregates.EntityMetaAggregate;

using Microsoft.AspNetCore.Http;
namespace Application.BI.BiReports.Services;

/// <summary>BI报表服务</summary>
[Scoped]
public class BiReportAppService
{
    private readonly IBiReportRepository _biReportRepository;
    private readonly IEntityMetaRepository _entityMetaRepository;
    private readonly IBiSqlExecutor _biSqlExecutor;
    private readonly BiReportDomainService _biReportDomainService;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IHttpContextAccessor _httpContextAccessor;
    private readonly BiReportQueryBuilder _queryBuilder;

    public BiReportAppService(
        IBiReportRepository biReportRepository,
        IEntityMetaRepository entityMetaRepository,
        IBiSqlExecutor biSqlExecutor,
        BiReportDomainService biReportDomainService,
        IUnitOfWork unitOfWork,
        IHttpContextAccessor httpContextAccessor,
        BiReportQueryBuilder queryBuilder)
    {
        _biReportRepository = biReportRepository;
        _entityMetaRepository = entityMetaRepository;
        _biSqlExecutor = biSqlExecutor;
        _biReportDomainService = biReportDomainService;
        _unitOfWork = unitOfWork;
        _httpContextAccessor = httpContextAccessor;
        _queryBuilder = queryBuilder;
    }

    /// <summary>获取所有可用数据源（按表名去重）</summary>
    public async Task<List<BiReportManageVo.DataSourceVo>> GetDataSourcesAsync()
    {
        var allMetas = await _entityMetaRepository.GetAllAsync();
        return allMetas
            .GroupBy(m => m.TableName)
            .Select(g =>
            {
                var first = g.First();
                return new BiReportManageVo.DataSourceVo
                {
                    Id = first.Id,
                    TableName = first.TableName,
                    EntityName = first.EntityName,
                    EntityDesc = first.EntityDesc
                };
            })
            .ToList();
    }

    /// <summary>获取指定数据表的列元数据</summary>
    public async Task<List<BiReportManageVo.TableColumnVo>> GetTableColumnsAsync(string tableName)
    {
        var metas = await _entityMetaRepository.GetByTableNameAsync(tableName);
        return metas.Select(m => new BiReportManageVo.TableColumnVo
        {
            Id = m.Id,
            TableName = m.TableName,
            ColumnName = m.ColumnName,
            FieldName = m.FieldName,
            FieldDesc = m.FieldDesc
        }).ToList();
    }

    /// <summary>分页查询报表</summary>
    public async Task<PageResult<BiReportManageVo.ReportVo>> GetPagedAsync(int page, int size, string? code, string? reportName, string? reportType, string? status)
    {
        size = Math.Min(size, 500);
        var query = _biReportRepository.GetQueryable().Current().Where(r => !r.Deleted);

        if (!string.IsNullOrEmpty(code))
            query = query.Where(r => r.Code.Contains(code));
        if (!string.IsNullOrEmpty(reportName))
            query = query.Where(r => r.ReportName.Contains(reportName));
        if (reportType.ParseOrNull<BiReport.ReportTypeEnum>() is { } typeEnum)
            query = query.Where(r => r.ReportType == typeEnum);
        if (status.ParseOrNull<BiReport.StatusEnum>() is { } statusEnum)
            query = query.Where(r => r.Status == statusEnum);

        var total = await query.CountAsync();
        var records = await query
            .OrderBy(r => r.Sort)
            .ThenByDescending(r => r.CreateTime)
            .Skip((page - 1) * size)
            .Take(size)
            .ToListAsync();

        var viewStats = await _biReportRepository.GetViewStatsAsync(records.Select(r => r.Code).ToList());

        return new PageResult<BiReportManageVo.ReportVo>
        {
            Records = records.Select(r =>
            {
                var stat = viewStats.TryGetValue(r.Code, out var value)
                    ? value
                    : (ViewCount: 0L, LastViewTime: (DateTime?)null);
                return BiReportManageVo.ReportVo.From(r, stat.ViewCount, stat.LastViewTime);
            }).ToList(),
            Total = total,
            Size = size,
            Current = page
        };
    }

    /// <summary>按编码获取报表</summary>
    public async Task<BiReportViewVo.ReportVo?> GetByCodeAsync(string code)
    {
        var report = await _biReportRepository.GetByCodeAsync(code);
        if (report == null)
            return null;

        var stat = await GetViewStatAsync(report.Code);
        return BiReportViewVo.ReportVo.From(report, stat.ViewCount, stat.LastViewTime);
    }

    /// <summary>创建报表（返回编码）</summary>
    public async Task<BiReportManageVo.ReportVo> CreateAsync(BiReportManageDto.SaveDto dto)
    {
        var report = new BiReport
        {
            Code = dto.Code ?? string.Empty,
            ReportName = dto.ReportName,
            ReportType = BiReport.ParseReportType(dto.ReportType),
            ReportIcon = dto.ReportIcon,
            Description = dto.Description,
            DataTableName = dto.DataTableName,
            TableName = string.IsNullOrWhiteSpace(dto.TableName) ? dto.DataTableName : dto.TableName,
            QuerySql = dto.QuerySql,
            QueryFields = dto.QueryFields,
            QueryJoins = dto.QueryJoins,
            QueryWhere = dto.QueryWhere,
            QueryGroupBy = dto.QueryGroupBy,
            QueryHaving = dto.QueryHaving,
            QueryOrderBy = dto.QueryOrderBy,
            QueryParams = dto.QueryParams,
            CacheEnabled = dto.CacheEnabled ?? false,
            CacheDuration = dto.CacheDuration ?? 0,
            DisplayConfig = dto.DisplayConfig,
            FilterConfig = dto.FilterConfig,
            PaginationEnabled = dto.PaginationEnabled ?? true,
            PageSize = dto.PageSize ?? 20,
            MaxPageSize = dto.MaxPageSize ?? 500,
            ExportEnabled = dto.ExportEnabled ?? false,
            ExportFormats = dto.ExportFormats,
            ExportMaxRows = dto.ExportMaxRows ?? 10000,
            Sort = dto.Sort ?? 0,
            Status = BiReport.ParseStatus(dto.Status)
        };
        if (dto.QueryTimeout.HasValue) report.QueryTimeout = dto.QueryTimeout.Value;

        if (string.IsNullOrWhiteSpace(report.Code))
            report.Code = report.GenerateCode();

        await _biReportDomainService.EnsureCodeUniqueAsync(report.Code);

        if (string.IsNullOrWhiteSpace(report.ReportName))
            report.ReportName = report.Code;

        _biReportRepository.Add(report);
        await _unitOfWork.CommitAsync();
        return BiReportManageVo.ReportVo.From(report, 0, null);
    }

    /// <summary>更新报表</summary>
    public async Task<BiReportManageVo.ReportVo> UpdateAsync(string code, BiReportManageDto.SaveDto dto)
    {
        var existing = await _biReportRepository.GetByCodeAsync(code);
        if (existing == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "报表不存在");

        var next = existing.Copy();
        next.ReportName = dto.ReportName;
        if (!string.IsNullOrEmpty(dto.ReportType)) next.ReportType = BiReport.ParseReportType(dto.ReportType);
        next.ReportIcon = dto.ReportIcon;
        next.Description = dto.Description;
        next.DataTableName = dto.DataTableName;
        next.TableName = string.IsNullOrWhiteSpace(dto.TableName) ? dto.DataTableName : dto.TableName;
        next.QuerySql = dto.QuerySql;
        next.QueryFields = dto.QueryFields;
        next.QueryJoins = dto.QueryJoins;
        next.QueryWhere = dto.QueryWhere;
        next.QueryGroupBy = dto.QueryGroupBy;
        next.QueryHaving = dto.QueryHaving;
        next.QueryOrderBy = dto.QueryOrderBy;
        next.QueryParams = dto.QueryParams;
        if (dto.QueryTimeout.HasValue) next.QueryTimeout = dto.QueryTimeout.Value;
        if (dto.CacheEnabled.HasValue) next.CacheEnabled = dto.CacheEnabled.Value;
        if (dto.CacheDuration.HasValue) next.CacheDuration = dto.CacheDuration.Value;
        next.DisplayConfig = dto.DisplayConfig;
        next.FilterConfig = dto.FilterConfig;
        if (dto.PaginationEnabled.HasValue) next.PaginationEnabled = dto.PaginationEnabled.Value;
        if (dto.PageSize.HasValue) next.PageSize = dto.PageSize.Value;
        if (dto.MaxPageSize.HasValue) next.MaxPageSize = dto.MaxPageSize.Value;
        if (dto.ExportEnabled.HasValue) next.ExportEnabled = dto.ExportEnabled.Value;
        next.ExportFormats = dto.ExportFormats;
        if (dto.ExportMaxRows.HasValue) next.ExportMaxRows = dto.ExportMaxRows.Value;
        if (dto.Sort.HasValue) next.Sort = dto.Sort.Value;
        if (!string.IsNullOrEmpty(dto.Status)) next.Status = BiReport.ParseStatus(dto.Status);

        _biReportRepository.Update(existing, next);
        await _unitOfWork.CommitAsync();

        var stat = await GetViewStatAsync(next.Code);
        return BiReportManageVo.ReportVo.From(next, stat.ViewCount, stat.LastViewTime);
    }

    /// <summary>删除报表</summary>
    public async Task DeleteAsync(string code)
    {
        var report = await _biReportRepository.GetByCodeAsync(code);
        if (report == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "报表不存在");

        _biReportRepository.Delete(report);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>复制报表（返回新编码）</summary>
    public async Task<BiReport> CopyAsync(string code, string newReportCode, string newReportName)
    {
        var source = await _biReportRepository.GetByCodeAsync(code);
        if (source == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "源报表不存在");

        await _biReportDomainService.EnsureCodeUniqueAsync(newReportCode);

        var copy = new BiReport
        {
            Code = newReportCode,
            ReportName = newReportName,
            ReportType = source.ReportType,
            ReportIcon = source.ReportIcon,
            Description = source.Description,
            DataTableName = source.DataTableName,
            TableName = source.TableName,
            QuerySql = source.QuerySql,
            QueryFields = source.QueryFields,
            QueryJoins = source.QueryJoins,
            QueryWhere = source.QueryWhere,
            QueryGroupBy = source.QueryGroupBy,
            QueryHaving = source.QueryHaving,
            QueryOrderBy = source.QueryOrderBy,
            QueryParams = source.QueryParams,
            QueryTimeout = source.QueryTimeout,
            CacheEnabled = source.CacheEnabled,
            CacheDuration = source.CacheDuration,
            DisplayConfig = source.DisplayConfig,
            FilterConfig = source.FilterConfig,
            PaginationEnabled = source.PaginationEnabled,
            PageSize = source.PageSize,
            MaxPageSize = source.MaxPageSize,
            ExportEnabled = source.ExportEnabled,
            ExportFormats = source.ExportFormats,
            ExportMaxRows = source.ExportMaxRows,
            Sort = source.Sort,
            Status = source.Status
        };

        _biReportRepository.Add(copy);
        await _unitOfWork.CommitAsync();
        return copy;
    }

    /// <summary>切换报表状态</summary>
    public async Task ToggleStatusAsync(string code, string status)
    {
        var report = await _biReportRepository.GetByCodeAsync(code);
        if (report == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "报表不存在");

        var next = report.Copy();
        next.Status = BiReport.ParseStatus(status);
        _biReportRepository.Update(report, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>执行报表查询</summary>
    public async Task<BiReportViewVo.ExecuteResultVo> ExecuteAsync(BiReportViewDto.ExecuteDto dto)
    {
        if (string.IsNullOrWhiteSpace(dto.Code))
            throw new BusinessException(StatusCodes.Status400BadRequest, "请指定报表编码");

        var report = await _biReportRepository.GetByCodeAsync(dto.Code);
        if (report == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "报表不存在");

        if (report.Status != BiReport.StatusEnum.ENABLED) 
        {
            return new BiReportViewVo.ExecuteResultVo();
        }

        var parameters = dto.Params ?? new Dictionary<string, object?>();
        var sql = _queryBuilder.BuildQuerySql(report, parameters, dto.FilterConfigs, dto.SortConfigs);

        var pageNum = dto.PageNum ?? 1;
        var pageSize = BiReportQueryBuilder.GetValidPageSize(report, dto.PageSize ?? 0);

        var startTime = DateTime.Now;
        BiQueryResult queryResult;
        try
        {
            if (report.PaginationEnabled)
                queryResult = await _biSqlExecutor.ExecuteQueryAsync(sql, parameters, pageNum, pageSize);
            else
                queryResult = await _biSqlExecutor.ExecuteQueryAsync(sql, parameters);
        }
        catch (Exception ex)
        {
            if (dto.Preview != true)
            {
                RecordHistory(report, dto, sql, startTime, DateTime.Now,
                    (int)(DateTime.Now - startTime).TotalMilliseconds, 0,
                    BiQueryHistory.QueryResultEnum.FAILED, ex.Message);
                await _unitOfWork.CommitAsync();
            }
            throw;
        }

        var columns = await GetReportColumnsByCodeAsync(report.Code);

        if (dto.Preview != true && dto.IsExport != true)
        {
            RecordHistory(report, dto, sql, startTime, DateTime.Now,
                (int)queryResult.ExecutionTime, queryResult.Data.Count,
                BiQueryHistory.QueryResultEnum.SUCCESS, null);
            await _unitOfWork.CommitAsync();
        }

        return new BiReportViewVo.ExecuteResultVo
        {
            Code = report.Code,
            ReportName = report.ReportName,
            Data = queryResult.Data,
            Total = queryResult.Total,
            PageNum = pageNum,
            PageSize = pageSize,
            ExecutionTime = queryResult.ExecutionTime,
            FromCache = false,
            Columns = columns
        };
    }

    /// <summary>记录一次报表导出历史</summary>
    public async Task RecordExportAsync(string reportCode, int rows, string? format)
    {
        var report = await _biReportRepository.GetByCodeAsync(reportCode);
        if (report == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "报表不存在");

        var context = _httpContextAccessor.HttpContext;
        var userCode = context?.User?.FindFirst("userCode")?.Value;
        var now = DateTime.Now;

        _biReportRepository.AddHistory(new BiQueryHistory
        {
            ReportCode = report.Code,
            ReportName = report.ReportName,
            DataTableName = report.DataTableName,
            QueryUserCode = userCode,
            QueryUserName = context?.User?.FindFirst("username")?.Value,
            StartTime = now,
            EndTime = now,
            QueryResult = BiQueryHistory.QueryResultEnum.SUCCESS,
            ResultCount = rows,
            IsExport = true,
            ExportFormat = BiQueryHistory.ParseExportFormat(format),
            ExportRows = rows,
            ExportTime = now,
            ClientIp = GetClientIp(context),
            UserAgent = context?.Request.Headers["User-Agent"].ToString()
        });

        await _unitOfWork.CommitAsync();
    }

    /// <summary>构造并登记一条查询历史（不提交）</summary>
    private void RecordHistory(
        BiReport report,
        BiReportViewDto.ExecuteDto dto,
        string sql,
        DateTime startTime,
        DateTime endTime,
        int executionTime,
        int resultCount,
        BiQueryHistory.QueryResultEnum result,
        string? errorMessage)
    {
        var context = _httpContextAccessor.HttpContext;
        var userCode = context?.User?.FindFirst("userCode")?.Value;

        _biReportRepository.AddHistory(new BiQueryHistory
        {
            ReportCode = report.Code,
            ReportName = report.ReportName,
            DataTableName = report.DataTableName,
            QueryUserCode = userCode,
            QueryUserName = context?.User?.FindFirst("username")?.Value,
            QueryParams = dto.Params is { Count: > 0 } ? JsonSerializer.Serialize(dto.Params, BiReport.ConfigJsonOptions) : null,
            QuerySql = sql,
            StartTime = startTime,
            EndTime = endTime,
            ExecutionTime = executionTime,
            QueryResult = result,
            ResultCount = resultCount,
            ErrorMessage = errorMessage,
            ClientIp = GetClientIp(context),
            UserAgent = context?.Request.Headers["User-Agent"].ToString()
        });
    }

    private static string? GetClientIp(HttpContext? context)
    {
        if (context == null)
            return null;

        var ip = context.Request.Headers["X-Forwarded-For"].FirstOrDefault();
        if (string.IsNullOrWhiteSpace(ip))
            ip = context.Request.Headers["X-Real-IP"].FirstOrDefault();
        if (string.IsNullOrWhiteSpace(ip))
            ip = context.Connection.RemoteIpAddress?.ToString();

        if (!string.IsNullOrWhiteSpace(ip) && ip.Contains(','))
            ip = ip.Split(',')[0].Trim();

        return ip;
    }

    /// <summary>获取报表列配置</summary>
    public async Task<List<BiReportViewVo.ExecuteResultVo.ColumnVo>> GetReportColumnsByCodeAsync(string code)
    {
        var report = await _biReportRepository.GetByCodeAsync(code);
        if (report == null)
            return new List<BiReportViewVo.ExecuteResultVo.ColumnVo>();

        if (!string.IsNullOrWhiteSpace(report.QueryFields))
        {
            var fields = BiReport.ParseConfigList<BiReportFieldConfig>(report.QueryFields);
            if (fields is { Count: > 0 })
            {
                return fields
                    .Where(f => f.IsDisplay != false)
                    .Select(f =>
                    {
                        var alias = !string.IsNullOrWhiteSpace(f.Alias) ? f.Alias! : BiReportQueryBuilder.GenerateFieldAlias(f);
                        return new BiReportViewVo.ExecuteResultVo.ColumnVo
                        {
                            ColumnName = alias,
                            DisplayName = !string.IsNullOrWhiteSpace(f.DisplayName)
                                ? f.DisplayName
                                : (!string.IsNullOrWhiteSpace(f.ColumnComment) ? f.ColumnComment : alias),
                            DataType = f.DataType,
                            DisplayOrder = f.DisplayOrder,
                            IsDisplay = true,
                            DictType = f.DictType
                        };
                    })
                    .OrderBy(c => c.DisplayOrder ?? int.MaxValue)
                    .ToList();
            }
        }

        if (string.IsNullOrWhiteSpace(report.DataTableName))
            return new List<BiReportViewVo.ExecuteResultVo.ColumnVo>();

        var metaColumns = await _entityMetaRepository.GetByTableNameAsync(report.DataTableName!);
        return metaColumns.Select(c => new BiReportViewVo.ExecuteResultVo.ColumnVo
        {
            ColumnName = c.ColumnName,
            DisplayName = !string.IsNullOrWhiteSpace(c.FieldName) ? c.FieldName : c.ColumnName,
            DataType = c.FieldType,
            DisplayOrder = 0,
            IsDisplay = true,
            DictType = null
        }).ToList();
    }

    /// <summary>获取报表统计信息（查看/失败/导出均来自查看流水）</summary>
    public async Task<BiReportManageVo.StatisticsVo> GetStatisticsAsync(string reportCode)
    {
        var todayStart = DateTime.Today;
        var todayEnd = todayStart.AddDays(1);
        var todayCount = await _biReportRepository.CountViewAsync(reportCode, todayStart, todayEnd);

        var weekStart = DateTime.Now.AddDays(-7);
        var weekCount = await _biReportRepository.CountViewAsync(reportCode, weekStart, null);

        var (totalCount, totalResultCount, avgExecutionTime) =
            await _biReportRepository.GetViewSummaryAsync(reportCode);
        var failCount = await _biReportRepository.CountFailedAsync(reportCode);
        var exportCount = await _biReportRepository.CountExportAsync(reportCode);

        return new BiReportManageVo.StatisticsVo
        {
            TotalCount = totalCount,
            TotalResultCount = totalResultCount,
            AvgExecutionTime = avgExecutionTime.HasValue
                ? Math.Round(avgExecutionTime.Value).ToString("0")
                : null,
            FailCount = failCount,
            ExportCount = exportCount,
            TodayCount = todayCount,
            WeekCount = weekCount
        };
    }

    /// <summary>获取报表查看记录（分页，按时间倒序）</summary>
    public async Task<BiReportHistoryVo.PageVo> GetHistoryAsync(
        string reportCode, int page, int size, DateTime? start, DateTime? end, bool? isExport)
    {
        var result = await _biReportRepository.GetHistoryPagedAsync(reportCode, page, size, start, end, isExport);
        return BiReportHistoryVo.PageVo.Project(result);
    }

    /// <summary>单报表查看聚合（次数 + 最后查看时间）</summary>
    private async Task<(long ViewCount, DateTime? LastViewTime)> GetViewStatAsync(string code)
    {
        var stats = await _biReportRepository.GetViewStatsAsync(new[] { code });
        return stats.TryGetValue(code, out var stat) ? stat : (0L, null);
    }

    // ==================== SQL 构建 ====================

    /// <summary>构建查询SQL</summary>
}