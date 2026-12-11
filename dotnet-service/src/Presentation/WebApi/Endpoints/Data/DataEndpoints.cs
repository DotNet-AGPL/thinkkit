using Application.Data.Dto;
using Application.Data.Services;
using Application.Data.Vo;
using Domain.Common;
using Domain.Data;
using Domain.Data.Models;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;
using Shared.Authorization;

namespace Presentation.Endpoints.Data;

/// <summary>
/// 数据管理接口（表浏览 + SQL 操作台）。
/// <para>浏览/查询：<c>sys:data</c>；写操作：<c>sys:data:write</c>（端点级覆盖组级规则）。</para>
/// </summary>
public static class DataEndpoints
{
    /// <summary>注册数据管理端点</summary>
    public static RouteGroupBuilder MapDataEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/data")
            .RequirePermission(PermissionCodes.Data)
            .WithTags("Data", "DataAdmin");

        // ---------- 表浏览 ----------

        group.MapGet("/tables", async (DataAdminAppService service, CancellationToken cancellationToken) =>
        {
            var result = await service.GetTablesAsync(cancellationToken);
            return Result<List<DataAdminVo.Table>>.Success(result).ToApiResult();
        });

        group.MapGet("/tables/{tableName}", async (
            string tableName,
            DataAdminAppService service,
            CancellationToken cancellationToken) =>
        {
            var result = await service.GetTableAsync(tableName, cancellationToken);
            return Result<DataAdminVo.TableDetail>.Success(result).ToApiResult();
        });

        group.MapGet("/tables/{tableName}/rows", async (
            string tableName,
            int? page,
            int? size,
            string? orderBy,
            bool? desc,
            string? keyword,
            bool? history,
            DataAdminAppService service,
            CancellationToken cancellationToken) =>
        {
            var query = new TableRowsQuery
            {
                TableName = tableName,
                Page = page ?? 1,
                Size = size ?? DataAdminConstants.PageSizeDefault,
                OrderBy = orderBy,
                Descending = desc ?? true,
                Keyword = keyword,
                IncludeHistory = history ?? false
            };

            var result = await service.GetRowsAsync(query, cancellationToken);
            return Result<DataAdminVo.TableRows>.Success(result).ToApiResult();
        });

        // ---------- SQL 操作台 ----------

        group.MapPost("/query", async (
            DataAdminDto.Query dto,
            HttpContext httpContext,
            DataAdminAppService service,
            CancellationToken cancellationToken) =>
        {
            var request = BuildRequest(dto.Sql, allowDml: false, httpContext);
            var result = await service.ExecuteAsync(request, confirm: null, cancellationToken);
            return Result<DataAdminVo.Execute>.Success(result).ToApiResult();
        });

        group.MapPost("/execute", async (
            DataAdminDto.Execute dto,
            HttpContext httpContext,
            DataAdminAppService service,
            CancellationToken cancellationToken) =>
        {
            var request = BuildRequest(dto.Sql, allowDml: true, httpContext);
            var result = await service.ExecuteAsync(request, dto.Confirm, cancellationToken);
            return Result<DataAdminVo.Execute>.Success(result).ToApiResult();
        }).RequirePermission(PermissionCodes.DataWrite);

        group.MapGet("/history", async (
            int? page,
            int? size,
            DataAdminAppService service,
            CancellationToken cancellationToken) =>
        {
            var result = await service.GetHistoryAsync(page ?? 1, size ?? 20, cancellationToken);
            return Result<PageResult<DataAdminVo.QueryLog>>.Success(result).ToApiResult();
        });

        return group;
    }

    private static SqlExecuteRequest BuildRequest(string sql, bool allowDml, HttpContext httpContext) => new()
    {
        Sql = sql,
        AllowDml = allowDml,
        OperatorCode = httpContext.User.FindFirst("userCode")?.Value,
        OperatorName = httpContext.User.FindFirst("username")?.Value,
        IpAddress = httpContext.Connection.RemoteIpAddress?.ToString()
    };
}
