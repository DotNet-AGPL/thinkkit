using Shared.Authorization;
using System.Security.Claims;
using Application.Identity.Menus.Dto;
using Application.Identity.Menus.Services;
using Application.Identity.Menus.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Identity;

/// <summary>菜单管理接口</summary>
public static class MenuEndpoints
{
    /// <summary>注册菜单管理端点</summary>
    public static RouteGroupBuilder MapMenuEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/menu")
            .RequirePermission(PermissionCodes.Menu)
            .WithTags("Identity", "Menu");

        group.MapGet("/nav", async (ClaimsPrincipal user, MenuAppService menuAppService) =>
        {
            var userCode = GetCurrentUserCode(user);
            if (string.IsNullOrEmpty(userCode))
            {
                return Result<List<MenuManageVo.NavVo>>
                    .Error(StatusCodes.Status401Unauthorized, "用户未登录")
                    .ToApiResult();
            }

            var result = await menuAppService.GetCurrentUserNavAsync(userCode);
            return Result<List<MenuManageVo.NavVo>>.Success(result).ToApiResult();
        })
            .AllowAnyAuthenticated();

        group.MapGet("/tree", async (MenuAppService menuAppService) =>
        {
            var result = await menuAppService.GetTreeAsync();
            return Result<List<MenuManageVo.MenuVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.Menu, PermissionCodes.Permission);

        group.MapGet("/tree/all", async (MenuAppService menuAppService) =>
        {
            var result = await menuAppService.GetTreeAllAsync();
            return Result<List<MenuManageVo.MenuVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.Menu, PermissionCodes.Permission);

        group.MapPost("", async (MenuManageDto.SaveDto request, MenuAppService menuAppService) =>
        {
            var result = await menuAppService.CreateAsync(request);
            return Result<MenuManageVo.ListVo>.Success(result).ToApiResult();
        });

        group.MapPut("/code/{code}", async (
            string code,
            MenuManageDto.SaveDto request,
            MenuAppService menuAppService) =>
        {
            await menuAppService.UpdateAsync(code, request);
            return Result.Success().ToApiResult();
        });

        group.MapDelete("/code/{code}", async (string code, MenuAppService menuAppService) =>
        {
            await menuAppService.DeleteAsync(code);
            return Result.Success().ToApiResult();
        });

        group.MapPut("/code/{code}/status/{status}", async (
            string code,
            bool status,
            MenuAppService menuAppService) =>
        {
            await menuAppService.ToggleStatusAsync(code, status);
            return Result.Success().ToApiResult();
        });

        return group;
    }

    private static string GetCurrentUserCode(ClaimsPrincipal user)
    {
        return user.FindFirst("userCode")?.Value ?? string.Empty;
    }
}
