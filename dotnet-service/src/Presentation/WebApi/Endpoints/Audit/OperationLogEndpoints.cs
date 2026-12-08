using Shared.Authorization;
using Application.Audit.Operations.Services;
using Application.Audit.Operations.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Audit;

/// <summary>操作日志接口</summary>
public static class OperationLogEndpoints
{
    /// <summary>注册操作日志端点</summary>
    public static RouteGroupBuilder MapOperationLogEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/operation-log")
            .RequirePermission(PermissionCodes.LogOperation)
            .WithTags("Audit", "OperationLog");

        group.MapGet("", async (
            OperationLogAppService operationLogAppService,
            int current = 1,
            int size = 10,
            string? operationType = null,
            string? targetTable = null,
            string? operatorCode = null,
            DateTime? startTime = null,
            DateTime? endTime = null,
            string? keyword = null) =>
        {
            var result = await operationLogAppService.GetPagedAsync(
                current,
                size,
                operationType,
                targetTable,
                operatorCode,
                startTime,
                endTime,
                keyword);
            return Result<PageResult<OperationLogManageVo.LogVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/operation-types", async (OperationLogAppService operationLogAppService) =>
        {
            var result = await operationLogAppService.GetOperationTypesAsync();
            return Result<List<OperationLogManageVo.TypeOptionVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/code/{code}", async (string code, OperationLogAppService operationLogAppService) =>
        {
            var result = await operationLogAppService.GetDetailAsync(code);
            return Result<OperationLogManageVo.DetailResponseVo>.Success(result!).ToApiResult();
        });

        return group;
    }
}
