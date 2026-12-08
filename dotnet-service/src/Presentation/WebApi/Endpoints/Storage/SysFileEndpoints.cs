using Shared.Authorization;
using Application.Storage.Files.Services;
using Application.Storage.Files.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Storage;

/// <summary>文件管理接口</summary>
public static class SysFileEndpoints
{
    /// <summary>注册文件管理端点</summary>
    public static RouteGroupBuilder MapSysFileEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/sysFile")
            .AllowAnyAuthenticated()
            .WithTags("Storage", "SysFile");

        group.MapGet("/page", async (
            SysFileAppService sysFileAppService,
            int pageNum = 1,
            int pageSize = 20,
            string? fileName = null,
            string? fileType = null,
            DateTime? startDate = null,
            DateTime? endDate = null) =>
        {
            var result = await sysFileAppService.GetPagedAsync(pageNum, pageSize, fileName, fileType, startDate, endDate);
            return Result<PageResult<SysFileVo>>.Success(result).ToApiResult();
        })
            .RequireAdminOnly();

        group.MapGet("/code/{code}", async (string code, SysFileAppService sysFileAppService) =>
        {
            var result = await sysFileAppService.GetDetailByCodeAsync(code);
            return Result<SysFileVo>.Success(result!).ToApiResult();
        });

        group.MapGet("/code/{code}/preview", async (string code, SysFileAppService sysFileAppService) =>
        {
            var result = await sysFileAppService.GetPreviewUrlByCodeAsync(code);
            return Result<string?>.Success(result).ToApiResult();
        });

        group.MapGet("/download/{code}", async (string code, SysFileAppService sysFileAppService) =>
            await DownloadFileAsync(code, sysFileAppService));

        group.MapPost("/upload", async (IFormFile file, SysFileAppService sysFileAppService) =>
            {
                using var stream = file.OpenReadStream();
                var result = await sysFileAppService.UploadAsync(stream, file.FileName, file.ContentType);
                return Result<SysFileVo>.Success(result).ToApiResult();
            })
            .DisableAntiforgery()
            .WithFormOptions(multipartBodyLengthLimit: long.MaxValue)
            .WithMetadata(new DisableRequestSizeLimitAttribute());

        group.MapDelete("/delete/{code}", async (string code, SysFileAppService sysFileAppService) =>
        {
            await sysFileAppService.DeleteAsync(code);
            return Result.Success().ToApiResult();
        })
            .RequireAdminOnly();

        group.MapDelete("/batch", async (List<string> codes, SysFileAppService sysFileAppService) =>
        {
            await sysFileAppService.BatchDeleteAsync(codes);
            return Result.Success().ToApiResult();
        })
            .RequireAdminOnly();

        return group;
    }

    /// <summary>下载文件（文件不存在时保持空 404）</summary>
    private static async Task<IResult> DownloadFileAsync(string code, SysFileAppService sysFileAppService)
    {
        var file = await sysFileAppService.GetByCodeAsync(code);
        if (file == default)
        {
            return global::Microsoft.AspNetCore.Http.Results.NotFound();
        }

        var physicalPath = sysFileAppService.ResolvePhysicalPath(file.FilePath);
        if (!System.IO.File.Exists(physicalPath))
        {
            return global::Microsoft.AspNetCore.Http.Results.NotFound();
        }

        return global::Microsoft.AspNetCore.Http.Results.File(
            physicalPath,
            "application/octet-stream",
            file.OriginalFileName,
            enableRangeProcessing: true);
    }
}
