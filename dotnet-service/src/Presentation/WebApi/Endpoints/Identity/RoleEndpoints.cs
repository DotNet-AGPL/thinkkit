using Shared.Authorization;
using Application.Identity.Menus.Services;
using Application.Identity.Menus.Vo;
using Application.Identity.Roles.Dto;
using Application.Identity.Roles.Services;
using Application.Identity.Roles.Vo;
using Domain.Common;
using Domain.Identity.Aggregates.RoleAggregate;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Identity;

/// <summary>角色管理接口</summary>
public static class RoleEndpoints
{
    /// <summary>注册角色管理端点</summary>
    public static RouteGroupBuilder MapRoleEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/role")
            .RequirePermission(PermissionCodes.Permission)
            .WithTags("Identity", "Role");

        group.MapGet("/list", async (RoleAppService roleAppService) =>
        {
            var result = await roleAppService.GetEnabledRolesAsync();
            return Result<List<RoleManageVo.DetailVo>>.Success(result).ToApiResult();
        });

        group.MapPost("", async (RoleManageDto.CreateDto request, RoleAppService roleAppService) =>
        {
            var result = await roleAppService.CreateAsync(request);
            return Result<RoleManageVo.DetailVo>.Success(result).ToApiResult();
        });

        group.MapPut("/{code}", async (
            string code,
            RoleManageDto.UpdateDto request,
            RoleAppService roleAppService) =>
        {
            await roleAppService.UpdateAsync(code, request);
            return Result.Success().ToApiResult();
        });

        group.MapDelete("/{code}", async (string code, RoleAppService roleAppService) =>
        {
            await roleAppService.DeleteAsync(code);
            return Result.Success().ToApiResult();
        });

        group.MapPut("/{roleCode}/home-menu", async (
            string roleCode,
            RoleAppService roleAppService,
            string? menuCode = null) =>
        {
            await roleAppService.SetRoleHomeMenuAsync(roleCode, menuCode);
            return Result.Success().ToApiResult();
        });

        group.MapGet("/{roleCode}/home-menu", async (string roleCode, RoleAppService roleAppService) =>
        {
            var result = await roleAppService.GetRoleHomeMenuCodeAsync(roleCode);
            return Result<string?>.Success(result).ToApiResult();
        });

        group.MapGet("/user/{userCode}/menus", async (string userCode, MenuAppService menuAppService) =>
        {
            var result = await menuAppService.GetUserMenuTreeAsync(userCode);
            return Result<List<MenuManageVo.MenuVo>>.Success(result).ToApiResult();
        })
            .RequireSelfOrPermission("userCode", PermissionCodes.Permission);

        group.MapGet("/user/{userCode}/permissions", async (
            string userCode,
            UserMenuGrantDomainService userMenuGrant) =>
        {
            var result = await userMenuGrant.GetUserPermissionsAsync(userCode);
            return Result<List<string>>.Success(result).ToApiResult();
        })
            .RequireSelfOrPermission("userCode", PermissionCodes.Permission);

        group.MapGet("/user/{userCode}/check-permission", async (
            string userCode,
            string permission,
            UserMenuGrantDomainService userMenuGrant) =>
        {
            var result = await userMenuGrant.CheckPermissionAsync(userCode, permission);
            return Result<bool>.Success(result).ToApiResult();
        })
            .RequireSelfOrPermission("userCode", PermissionCodes.Permission);

        group.MapGet("/user/{userCode}/home-menu", async (
            string userCode,
            RoleAppService roleAppService) =>
        {
            var menu = await roleAppService.GetUserHomeMenuAsync(userCode);
            return Result<MenuManageVo.MenuVo?>
                .Success(menu == null ? null : MenuManageVo.MenuVo.From(menu))
                .ToApiResult();
        })
            .RequireSelfOrPermission("userCode", PermissionCodes.Permission);

        return group;
    }
}
