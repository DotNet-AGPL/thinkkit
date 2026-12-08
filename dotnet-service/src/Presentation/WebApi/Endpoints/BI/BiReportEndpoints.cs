using Shared.Authorization;
using Application.BI.BiReports.Dto;
using Application.BI.BiReports.Services;
using Application.BI.BiReports.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.BI;

/// <summary>BI报表接口</summary>
public static class BiReportEndpoints
{
    /// <summary>注册 BI 报表端点</summary>
    public static RouteGroupBuilder MapBiReportEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/bi-report")
            .RequirePermission(PermissionCodes.BiReportView)
            .WithTags("BI", "BiReport");

        group.MapGet("", async (
            BiReportAppService biReportAppService,
            int pageNum = 1,
            int pageSize = 10,
            string? code = null,
            string? reportName = null,
            string? reportType = null,
            string? status = null) =>
        {
            var result = await biReportAppService.GetPagedAsync(
                pageNum,
                pageSize,
                code,
                reportName,
                reportType,
                status);
            return Result<PageResult<BiReportManageVo.ReportVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/data-sources", async (BiReportAppService biReportAppService) =>
        {
            var result = await biReportAppService.GetDataSourcesAsync();
            return Result<List<BiReportManageVo.DataSourceVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/data-sources/{tableName}/columns", async (
            string tableName,
            BiReportAppService biReportAppService) =>
        {
            var result = await biReportAppService.GetTableColumnsAsync(tableName);
            return Result<List<BiReportManageVo.TableColumnVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/code/{reportCode}", async (
            string reportCode,
            BiReportAppService biReportAppService) =>
        {
            var result = await biReportAppService.GetByCodeAsync(reportCode);
            return Result<BiReportViewVo.ReportVo>.Success(result!).ToApiResult();
        });

        group.MapGet("/code/{reportCode}/statistics", async (
            string reportCode,
            BiReportAppService biReportAppService) =>
        {
            var result = await biReportAppService.GetStatisticsAsync(reportCode);
            return Result<BiReportManageVo.StatisticsVo>.Success(result).ToApiResult();
        });

        group.MapGet("/code/{reportCode}/history", async (
            string reportCode,
            BiReportAppService biReportAppService,
            int pageNum = 1,
            int pageSize = 20,
            DateTime? start = null,
            DateTime? end = null,
            bool? isExport = null) =>
        {
            var result = await biReportAppService.GetHistoryAsync(
                reportCode,
                pageNum,
                pageSize,
                start,
                end,
                isExport);
            return Result<BiReportHistoryVo.PageVo>.Success(result).ToApiResult();
        });

        group.MapPost("", async (
            BiReportManageDto.SaveDto dto,
            BiReportAppService biReportAppService) =>
        {
            var result = await biReportAppService.CreateAsync(dto);
            return Result<string>.Success(result.Code, "创建成功").ToApiResult();
        })
            .RequirePermission(PermissionCodes.BiReportConfig);

        group.MapPut("/code/{reportCode}", async (
            string reportCode,
            BiReportManageDto.SaveDto dto,
            BiReportAppService biReportAppService) =>
        {
            await biReportAppService.UpdateAsync(reportCode, dto);
            return Result.Success(null, "更新成功").ToApiResult();
        })
            .RequirePermission(PermissionCodes.BiReportConfig);

        group.MapDelete("/code/{reportCode}", async (
            string reportCode,
            BiReportAppService biReportAppService) =>
        {
            await biReportAppService.DeleteAsync(reportCode);
            return Result.Success(null, "删除成功").ToApiResult();
        })
            .RequirePermission(PermissionCodes.BiReportConfig);

        group.MapPost("/code/{reportCode}/copy", async (
            string reportCode,
            BiReportAppService biReportAppService,
            string newReportCode,
            string newReportName) =>
        {
            var result = await biReportAppService.CopyAsync(reportCode, newReportCode, newReportName);
            return Result<string>.Success(result.Code, "复制成功").ToApiResult();
        })
            .RequirePermission(PermissionCodes.BiReportConfig);

        group.MapPut("/code/{reportCode}/status", async (
            string reportCode,
            BiReportAppService biReportAppService,
            string status) =>
        {
            await biReportAppService.ToggleStatusAsync(reportCode, status);
            return Result.Success(null, "状态更新成功").ToApiResult();
        })
            .RequirePermission(PermissionCodes.BiReportConfig);

        group.MapPost("/execute", async (
            BiReportViewDto.ExecuteDto dto,
            BiReportAppService biReportAppService) =>
        {
            var result = await biReportAppService.ExecuteAsync(dto);
            return Result<BiReportViewVo.ExecuteResultVo>.Success(result).ToApiResult();
        });

        group.MapPost("/code/{reportCode}/export-log", async (
            string reportCode,
            BiReportAppService biReportAppService,
            int rows,
            string? format = null) =>
        {
            await biReportAppService.RecordExportAsync(reportCode, rows, format);
            return Result.Success().ToApiResult();
        });

        return group;
    }
}
