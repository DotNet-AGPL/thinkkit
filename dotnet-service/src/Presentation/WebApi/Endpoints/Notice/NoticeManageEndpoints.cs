using Shared.Authorization;
using Application.Notice.Notice.Dto;
using Application.Notice.Notice.Services;
using Application.Notice.Notice.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Notice;

/// <summary>系统公告管理接口（仅管理员）</summary>
public static class NoticeManageEndpoints
{
    /// <summary>注册系统公告管理端点</summary>
    public static RouteGroupBuilder MapNoticeManageEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/notice/manage")
            .RequirePermission(PermissionCodes.Notice)
            .RequireAuthorization("Admin")
            .WithTags("Notice", "NoticeManage");

        group.MapGet("/page", async (
            NoticeAppService noticeAppService,
            int page = 1,
            int size = 10,
            string? keyword = null,
            string? noticeType = null,
            bool? status = null) =>
        {
            var result = await noticeAppService.GetPagedAsync(page, size, keyword, noticeType, status);
            return Result<PageResult<NoticeManageVo.PageVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/code/{code}", async (string code, NoticeAppService noticeAppService) =>
        {
            var result = await noticeAppService.GetByCodeAsync(code);
            return Result<NoticeManageVo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapPost("", async (
            NoticeManageDto.SaveDto request,
            NoticeAppService noticeAppService) =>
        {
            var result = await noticeAppService.CreateAsync(request);
            return Result<NoticeManageVo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapPut("/code/{code}", async (
            string code,
            NoticeManageDto.SaveDto request,
            NoticeAppService noticeAppService) =>
        {
            var result = await noticeAppService.UpdateAsync(code, request);
            return Result<NoticeManageVo.DetailVo>.Success(result!).ToApiResult();
        });

        group.MapPut("/code/{code}/status", async (
            string code,
            bool status,
            NoticeAppService noticeAppService) =>
        {
            await noticeAppService.ToggleStatusAsync(code, status);
            return Result.Success().ToApiResult();
        });

        group.MapDelete("/code/{code}", async (string code, NoticeAppService noticeAppService) =>
        {
            await noticeAppService.DeleteAsync(code);
            return Result.Success().ToApiResult();
        });

        return group;
    }
}
