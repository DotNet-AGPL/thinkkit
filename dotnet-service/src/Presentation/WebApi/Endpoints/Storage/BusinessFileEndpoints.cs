using Shared.Authorization;
using Application.Storage.BusinessFile.Dto;
using Application.Storage.BusinessFile.Services;
using Application.Storage.BusinessFile.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Storage;

/// <summary>业务文件管理接口</summary>
public static class BusinessFileEndpoints
{
    /// <summary>注册业务文件管理端点</summary>
    public static RouteGroupBuilder MapBusinessFileEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/business-file/manage")
            .RequirePermission(PermissionCodes.FileBusiness)
            .WithTags("Storage", "BusinessFile");

        group.MapGet("/page", async (
            BusinessFileAppService businessFileAppService,
            int page = 1,
            int size = 10,
            string? keyword = null) =>
        {
            var result = await businessFileAppService.GetPagedAsync(page, size, keyword);
            return Result<PageResult<BusinessFileManageVo.PageVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/code/{code}", async (string code, BusinessFileAppService businessFileAppService) =>
        {
            var result = await businessFileAppService.GetByCodeAsync(code);
            return Result<BusinessFileManageVo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapPost("", async (
            BusinessFileManageDto.SaveDto request,
            BusinessFileAppService businessFileAppService) =>
        {
            var result = await businessFileAppService.CreateAsync(request);
            return Result<BusinessFileManageVo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapPut("/code/{code}", async (
            string code,
            BusinessFileManageDto.SaveDto request,
            BusinessFileAppService businessFileAppService) =>
        {
            var result = await businessFileAppService.UpdateAsync(code, request);
            return Result<BusinessFileManageVo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapDelete("/code/{code}", async (
            string code,
            BusinessFileAppService businessFileAppService) =>
        {
            await businessFileAppService.DeleteAsync(code);
            return Result.Success().ToApiResult();
        });

        return group;
    }
}
