using Shared.Authorization;
using System.Security.Claims;
using Application.Audit.LoginHistory.Dto;
using Application.Audit.LoginHistory.Services;
using Application.Audit.LoginHistory.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Audit;

/// <summary>登录历史管理接口</summary>
public static class LoginHistoryEndpoints
{
    /// <summary>注册登录历史管理端点</summary>
    public static RouteGroupBuilder MapLoginHistoryEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/login-history")
            .RequirePermission(PermissionCodes.LogLogin)
            .WithTags("Audit", "LoginHistory");

        group.MapPost("/list", async (
            LoginHistoryManageDto.QueryDto request,
            LoginHistoryAppService loginHistoryAppService) =>
        {
            var result = await loginHistoryAppService.QueryPagedAsync(request);
            return Result<PageResult<LoginHistoryManageVo.LogVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/my/active-sessions", async (
            ClaimsPrincipal user,
            LoginHistoryAppService loginHistoryAppService) =>
        {
            var tokenId = user.FindFirst("tokenId")?.Value;
            var result = await loginHistoryAppService.GetActiveSessionByTokenIdAsync(tokenId!);
            return Result<LoginHistoryManageVo.LogVo?>.Success(result).ToApiResult();
        })
            .AllowAnyAuthenticated();

        group.MapPost("/force-logout/{historyId}", async (
            long historyId,
            LoginHistoryAppService loginHistoryAppService) =>
        {
            await loginHistoryAppService.ForceLogoutAsync(historyId);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.ForceLogout);

        group.MapGet("/statistics/today", async (LoginHistoryAppService loginHistoryAppService) =>
        {
            var todayStart = DateTime.Today;
            var result = await loginHistoryAppService.GetLoginStatisticsAsync(todayStart, DateTime.Now);
            return Result<LoginHistoryManageVo.StatisticsVo>.Success(result).ToApiResult();
        });

        group.MapPost("/cleanup", async (
            DateTime beforeDate,
            LoginHistoryAppService loginHistoryAppService) =>
        {
            var count = await loginHistoryAppService.CleanupOldRecordsAsync(beforeDate);
            return Result<int>.Success(count).ToApiResult();
        });

        group.MapGet("/suggestions/username", async (
            string keyword,
            LoginHistoryAppService loginHistoryAppService,
            int limit = 10) =>
        {
            var result = await loginHistoryAppService.GetUsernameSuggestionsAsync(keyword, limit);
            return Result<List<string>>.Success(result).ToApiResult();
        });

        return group;
    }
}
