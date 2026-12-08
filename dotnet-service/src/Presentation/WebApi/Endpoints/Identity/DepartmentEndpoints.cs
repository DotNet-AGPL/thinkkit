using Shared.Authorization;
using Application.Identity.Departments.Dto;
using Application.Identity.Departments.Services;
using Application.Identity.Departments.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Identity;

/// <summary>部门管理接口</summary>
public static class DepartmentEndpoints
{
    /// <summary>注册部门管理端点</summary>
    public static RouteGroupBuilder MapDepartmentEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/department")
            .RequirePermission(PermissionCodes.Department)
            .WithTags("Identity", "Department");

        group.MapGet("/tree", async (DepartmentAppService departmentAppService) =>
        {
            var result = await departmentAppService.GetTreeAsync();
            return Result<List<DepartmentManageVo.DetailVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.Permission);

        group.MapGet("/tree/all", async (DepartmentAppService departmentAppService) =>
        {
            var result = await departmentAppService.GetTreeAllAsync();
            return Result<List<DepartmentManageVo.DetailVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.Department);

        group.MapGet("/selector", async (DepartmentAppService departmentAppService) =>
        {
            var result = await departmentAppService.GetSimpleTreeAsync();
            return Result<List<DepartmentManageVo.TreeVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.User);

        group.MapGet("/post-categories", async (DepartmentAppService departmentAppService) =>
        {
            var result = await departmentAppService.GetPostCategoriesAsync();
            return Result<List<string>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.Department);

        group.MapGet("/post-levels", async (DepartmentAppService departmentAppService) =>
        {
            var result = await departmentAppService.GetPostLevelsAsync();
            return Result<List<DepartmentManageVo.PostLevelVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.Department);

        group.MapGet("/user-options", async (DepartmentAppService departmentAppService) =>
        {
            var result = await departmentAppService.GetUserOptionsAsync();
            return Result<List<DepartmentManageVo.UserOptionVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.Department, PermissionCodes.User);

        group.MapGet("/code/{code}", async (string code, DepartmentAppService departmentAppService) =>
        {
            var result = await departmentAppService.GetByCodeAsync(code);
            return Result<DepartmentManageVo.ListVo>.Success(result).ToApiResult();
        });

        group.MapPost("", async (DepartmentManageDto.SaveDto request, DepartmentAppService departmentAppService) =>
        {
            var result = await departmentAppService.CreateAsync(request);
            return Result<DepartmentManageVo.ListVo>.Success(result).ToApiResult();
        });

        group.MapPut("/code/{code}", async (
            string code,
            DepartmentManageDto.SaveDto request,
            DepartmentAppService departmentAppService) =>
        {
            var result = await departmentAppService.UpdateAsync(code, request);
            return Result<DepartmentManageVo.ListVo>.Success(result).ToApiResult();
        });

        group.MapDelete("/code/{code}", async (string code, DepartmentAppService departmentAppService) =>
        {
            await departmentAppService.DeleteAsync(code);
            return Result.Success().ToApiResult();
        });

        group.MapPut("/code/{code}/status/{status}", async (
            string code,
            string status,
            DepartmentAppService departmentAppService) =>
        {
            await departmentAppService.UpdateStatusAsync(code, status);
            return Result.Success().ToApiResult();
        });

        group.MapPut("/code/{code}/master", async (string code, DepartmentAppService departmentAppService) =>
        {
            await departmentAppService.SetMasterOrgAsync(code);
            return Result.Success().ToApiResult();
        });

        group.MapPut("/code/{code}/unmaster", async (string code, DepartmentAppService departmentAppService) =>
        {
            await departmentAppService.UnsetMasterOrgAsync(code);
            return Result.Success().ToApiResult();
        });

        // 原 Controller 使用 ~/api/post/department/{deptCode}，不能再挂 /department 前缀。
        api.MapGet("/post/department/{deptCode}", async (
                string deptCode,
                DepartmentAppService departmentAppService) =>
            {
                var result = await departmentAppService.GetPostsAsync(deptCode);
                return Result<List<DepartmentManageVo.PostVo>>.Success(result).ToApiResult();
            })
            .RequirePermission(PermissionCodes.Permission, PermissionCodes.User)
            .WithTags("Identity", "Department");

        return group;
    }
}
