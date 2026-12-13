using Shared.Authorization;
using System.Security.Claims;
using Application.Identity.Users.Dto;
using Application.Identity.Users.Services;
using Application.Identity.Users.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Identity;

/// <summary>用户管理接口</summary>
public static class UserEndpoints
{
    /// <summary>注册用户管理端点</summary>
    public static RouteGroupBuilder MapUserEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/user")
            .RequirePermission(PermissionCodes.User)
            .WithTags("Identity", "User");

        group.MapGet("/page", async (
            UserAppService userAppService,
            int page = 1,
            int size = 20,
            string? keyword = null,
            string? deptCode = null,
            string? status = null) =>
        {
            var result = await userAppService.GetPagedAsync(page, size, keyword, deptCode, status);
            return Result<PageResult<UserManageVo.PageVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.User, PermissionCodes.Permission);

        group.MapGet("/me", async (ClaimsPrincipal user, UserAppService userAppService) =>
        {
            var userCode = GetCurrentUserCode(user);
            var result = await userAppService.GetCurrentUserAsync(userCode);
            return Result<UserManageVo.DetailVo>.Success(result!).ToApiResult();
        })
            .AllowAnyAuthenticated();

        group.MapPut("/me", async (
            UserManageDto.UpdateProfileDto request,
            ClaimsPrincipal user,
            UserAppService userAppService) =>
        {
            var userCode = GetCurrentUserCode(user);
            await userAppService.UpdateCurrentProfileAsync(userCode, request);
            return Result.Success().ToApiResult();
        })
            .AllowAnyAuthenticated();

        group.MapPut("/me/password", async (
            UserManageDto.ChangePasswordDto request,
            ClaimsPrincipal user,
            UserAppService userAppService) =>
        {
            var userCode = GetCurrentUserCode(user);
            await userAppService.ChangePasswordAsync(userCode, request);
            return Result.Success().ToApiResult();
        })
            .AllowAnyAuthenticated();

        group.MapGet("/{userCode}", async (string userCode, UserAppService userAppService) =>
        {
            var result = await userAppService.GetByCodeAsync(userCode);
            return Result<UserManageVo.DetailVo>.Success(result!).ToApiResult();
        })
            .RequireSelfOrPermission("userCode", PermissionCodes.User);

        group.MapPost("", async (UserManageDto.CreateDto request, UserAppService userAppService) =>
        {
            var user = await userAppService.CreateAsync(request);
            return Result<Dictionary<string, string?>>.Success(new() { ["code"] = user.Code }).ToApiResult();
        });

        group.MapPut("", async (UserManageDto.UpdateDto request, UserAppService userAppService) =>
        {
            await userAppService.UpdateAsync(request);
            return Result.Success().ToApiResult();
        });

        group.MapDelete("/{userCode}", async (string userCode, UserAppService userAppService) =>
        {
            await userAppService.DeleteAsync(userCode);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.UserDelete);

        group.MapPut("/{userCode}/reset-password", async (
            string userCode,
            UserAppService userAppService,
            string? newPassword = null) =>
        {
            await userAppService.ResetPasswordAsync(userCode, newPassword);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.UserResetPassword);

        return group;
    }

    private static string GetCurrentUserCode(ClaimsPrincipal user)
    {
        return user.FindFirst("userCode")?.Value ?? string.Empty;
    }
}
