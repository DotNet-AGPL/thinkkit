using Shared.Authorization;
using Application.Audit.OnlineUsers.Dto;
using Application.Audit.OnlineUsers.Services;
using Application.Audit.OnlineUsers.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Audit;

/// <summary>在线用户管理接口</summary>
public static class OnlineUserEndpoints
{
    /// <summary>注册在线用户管理端点</summary>
    public static RouteGroupBuilder MapOnlineUserEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/online-user")
            .RequirePermission(PermissionCodes.LogOnline)
            .WithTags("Audit", "OnlineUser");

        group.MapPost("/list", async (
            OnlineUserManageDto.QueryDto request,
            OnlineUserAppService onlineUserAppService) =>
        {
            var result = await onlineUserAppService.GetOnlineUsersAsync(request);
            return Result<PageResult<OnlineUserManageVo.UserVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/statistics", async (OnlineUserAppService onlineUserAppService) =>
        {
            var result = await onlineUserAppService.GetStatisticsAsync();
            return Result<OnlineUserManageVo.StatisticsVo>.Success(result).ToApiResult();
        });

        group.MapPost("/force-logout/{tokenId}", async (
            string tokenId,
            OnlineUserAppService onlineUserAppService) =>
        {
            var success = await onlineUserAppService.ForceLogoutAsync(tokenId);
            if (success)
            {
                return Result.Success(null, "强制下线成功").ToApiResult();
            }

            return Result.Error("会话不存在或已下线").ToApiResult();
        })
            .RequirePermission(PermissionCodes.ForceLogout);

        return group;
    }
}
