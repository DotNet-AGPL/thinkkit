using Shared.Authorization;
using Application.Storage.PersonalFile.Dto;
using Application.Storage.PersonalFile.Services;
using Application.Storage.PersonalFile.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Storage;

/// <summary>个人文件管理接口</summary>
public static class PersonalFileEndpoints
{
    /// <summary>注册个人文件管理端点</summary>
    public static RouteGroupBuilder MapPersonalFileEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/personal-file/manage")
            .RequirePermission(PermissionCodes.FilePersonal)
            .WithTags("Storage", "PersonalFile");

        group.MapGet("/page", async (
            PersonalFileAppService personalFileAppService,
            int page = 1,
            int size = 10,
            string? keyword = null) =>
        {
            var result = await personalFileAppService.GetPagedAsync(page, size, keyword);
            return Result<PageResult<PersonalFileManageVo.PageVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/code/{code}", async (string code, PersonalFileAppService personalFileAppService) =>
        {
            var result = await personalFileAppService.GetByCodeAsync(code);
            return Result<PersonalFileManageVo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapPost("", async (
            PersonalFileManageDto.SaveDto request,
            PersonalFileAppService personalFileAppService) =>
        {
            var result = await personalFileAppService.CreateAsync(request);
            return Result<PersonalFileManageVo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapPut("/code/{code}", async (
            string code,
            PersonalFileManageDto.SaveDto request,
            PersonalFileAppService personalFileAppService) =>
        {
            var result = await personalFileAppService.UpdateAsync(code, request);
            return Result<PersonalFileManageVo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapDelete("/code/{code}", async (
            string code,
            PersonalFileAppService personalFileAppService) =>
        {
            await personalFileAppService.DeleteAsync(code);
            return Result.Success().ToApiResult();
        });

        return group;
    }
}
