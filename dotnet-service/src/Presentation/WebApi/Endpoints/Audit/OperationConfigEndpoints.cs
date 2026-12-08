using Shared.Authorization;
using Application.Audit.OperationConfigs.Dto;
using Application.Audit.OperationConfigs.Services;
using Application.Audit.OperationConfigs.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Audit;

/// <summary>操作记录配置接口</summary>
public static class OperationConfigEndpoints
{
    /// <summary>注册操作记录配置端点</summary>
    public static RouteGroupBuilder MapOperationConfigEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/operation-config")
            .RequirePermission(PermissionCodes.OperationConfig)
            .WithTags("Audit", "OperationConfig");

        group.MapGet("/entities", async (OperationConfigAppService operationConfigAppService) =>
        {
            var result = await operationConfigAppService.GetAvailableEntitiesAsync();
            return Result<List<OperationConfigManageVo.EntityInfoVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/table/{tableName}/fields", async (
            string tableName,
            OperationConfigAppService operationConfigAppService) =>
        {
            var result = await operationConfigAppService.GetTableFieldsAsync(tableName);
            return Result<List<OperationConfigManageVo.FieldInfoVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/page", async (
            OperationConfigAppService operationConfigAppService,
            int page = 1,
            int size = 10,
            string? tableName = null) =>
        {
            var result = await operationConfigAppService.GetPagedAsync(page, size, tableName);
            return Result<PageResult<OperationConfigManageDto.ConfigDto>>.Success(result).ToApiResult();
        });

        group.MapPost("", async (
            OperationConfigManageDto.ConfigDto dto,
            OperationConfigAppService operationConfigAppService) =>
        {
            await operationConfigAppService.CreateAsync(dto);
            return Result.Success(null, "创建成功").ToApiResult();
        });

        group.MapPut("/code/{code}", async (
            string code,
            OperationConfigManageDto.ConfigDto dto,
            OperationConfigAppService operationConfigAppService) =>
        {
            await operationConfigAppService.UpdateAsync(code, dto);
            return Result.Success(null, "更新成功").ToApiResult();
        });

        group.MapDelete("/code/{code}", async (string code, OperationConfigAppService operationConfigAppService) =>
        {
            await operationConfigAppService.DeleteAsync(code);
            return Result.Success(null, "删除成功").ToApiResult();
        });

        group.MapPut("/code/{code}/toggle-intercept", async (
            string code,
            bool enabled,
            OperationConfigAppService operationConfigAppService) =>
        {
            await operationConfigAppService.ToggleInterceptAsync(code, enabled);
            return Result.Success(null, "状态更新成功").ToApiResult();
        });

        return group;
    }
}
