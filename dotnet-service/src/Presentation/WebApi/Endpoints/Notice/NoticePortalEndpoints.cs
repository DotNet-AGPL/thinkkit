using Shared.Authorization;
using Application.Notice.Notice.Services;
using Application.Notice.Notice.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Notice;

/// <summary>系统公告门户接口（登录即可）</summary>
public static class NoticePortalEndpoints
{
    /// <summary>注册系统公告门户端点</summary>
    public static RouteGroupBuilder MapNoticePortalEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/notice")
            .AllowAnyAuthenticated()
            .WithTags("Notice", "NoticePortal");

        group.MapGet("/published", async (
            NoticeAppService noticeAppService,
            int limit = 8) =>
        {
            var result = await noticeAppService.GetPublishedAsync(limit);
            return Result<List<NoticePortalVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/published/page", async (
            NoticeAppService noticeAppService,
            int page = 1,
            int size = 10,
            string? keyword = null,
            string? noticeType = null,
            DateTime? startDate = null,
            DateTime? endDate = null) =>
        {
            var result = await noticeAppService.GetPublishedPagedAsync(
                page,
                size,
                keyword,
                noticeType,
                startDate,
                endDate);
            return Result<PageResult<NoticePortalVo>>.Success(result).ToApiResult();
        });

        return group;
    }
}
