using Shared.Authorization;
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

/// <summary>角色成员管理接口</summary>
public static class RoleMemberEndpoints
{
    /// <summary>注册角色成员管理端点</summary>
    public static RouteGroupBuilder MapRoleMemberEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/role-member")
            .RequirePermission(PermissionCodes.Permission)
            .WithTags("Identity", "RoleMember");

        group.MapGet("/{roleCode}/users", async (string roleCode, RoleAppService roleAppService) =>
        {
            var result = await roleAppService.GetUserMembersAsync(roleCode);
            return Result<List<RoleManageVo.UserVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/{roleCode}/departments", async (string roleCode, RoleAppService roleAppService) =>
        {
            var result = await roleAppService.GetDepartmentMembersAsync(roleCode);
            return Result<List<RoleManageVo.DepartmentVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/{roleCode}/posts", async (string roleCode, RoleAppService roleAppService) =>
        {
            var result = await roleAppService.GetPostMembersAsync(roleCode);
            return Result<List<RoleManageVo.PostVo>>.Success(result).ToApiResult();
        });

        group.MapDelete("/{roleCode}/user/{userCode}", async (
            string roleCode,
            string userCode,
            RoleAppService roleAppService) =>
        {
            await roleAppService.RemoveMemberAsync(roleCode, userCode, RoleMember.MemberTypeEnum.USER);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.PermissionAssign);

        group.MapDelete("/{roleCode}/department/{deptCode}", async (
            string roleCode,
            string deptCode,
            RoleAppService roleAppService) =>
        {
            await roleAppService.RemoveMemberAsync(roleCode, deptCode, RoleMember.MemberTypeEnum.DEPARTMENT);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.PermissionAssign);

        group.MapDelete("/{roleCode}/post/{postCode}", async (
            string roleCode,
            string postCode,
            RoleAppService roleAppService) =>
        {
            await roleAppService.RemoveMemberAsync(roleCode, postCode, RoleMember.MemberTypeEnum.POST);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.PermissionAssign);

        group.MapPost("/assign-menus", async (
            RoleManageDto.AssignMenusDto request,
            RoleAppService roleAppService) =>
        {
            await roleAppService.AssignMenusAsync(request.RoleCode, request.MenuCodes);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.PermissionAssign);

        group.MapPost("/assign-members", async (
            RoleManageDto.SyncMembersDto request,
            RoleAppService roleAppService) =>
        {
            await SyncMembersAsync(request, roleAppService);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.PermissionAssign);

        group.MapGet("/{roleCode}/menus", async (string roleCode, RoleAppService roleAppService) =>
        {
            var result = await roleAppService.GetMenusAsync(roleCode);
            return Result<List<RoleManageVo.MenuVo>>.Success(result).ToApiResult();
        });

        return group;
    }

    /// <summary>同步角色成员（用户/部门/岗位三类）</summary>
    private static async Task SyncMembersAsync(
        RoleManageDto.SyncMembersDto request,
        RoleAppService roleAppService)
    {
        await roleAppService.SyncRoleMembersAsync(
            request.RoleCode,
            request.UserCodes?.Add ?? new List<string>(),
            request.UserCodes?.Remove ?? new List<string>(),
            RoleMember.MemberTypeEnum.USER);

        await roleAppService.SyncRoleMembersAsync(
            request.RoleCode,
            request.DeptCodes?.Add ?? new List<string>(),
            request.DeptCodes?.Remove ?? new List<string>(),
            RoleMember.MemberTypeEnum.DEPARTMENT);

        await roleAppService.SyncRoleMembersAsync(
            request.RoleCode,
            request.PostCodes?.Add ?? new List<string>(),
            request.PostCodes?.Remove ?? new List<string>(),
            RoleMember.MemberTypeEnum.POST);
    }
}
