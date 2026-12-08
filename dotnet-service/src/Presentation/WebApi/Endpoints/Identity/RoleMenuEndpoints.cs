using Shared.Authorization;
using Application.Identity.Roles.Services;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Identity;

/// <summary>角色菜单管理接口</summary>
public static class RoleMenuEndpoints
{
    /// <summary>注册角色菜单管理端点</summary>
    public static RouteGroupBuilder MapRoleMenuEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/role-menu")
            .RequirePermission(PermissionCodes.Permission)
            .WithTags("Identity", "RoleMenu");

        group.MapDelete("/{roleCode}/menu/{menuCode}", async (
            string roleCode,
            string menuCode,
            RoleAppService roleAppService) =>
        {
            await roleAppService.RemoveMenuAsync(roleCode, menuCode);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.PermissionAssign);

        return group;
    }
}
