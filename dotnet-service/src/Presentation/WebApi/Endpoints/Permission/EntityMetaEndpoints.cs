using Shared.Authorization;
using Application.Permission.Services;
using Application.Permission.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints.Permission;

/// <summary>实体元数据接口</summary>
public static class EntityMetaEndpoints
{
    /// <summary>注册实体元数据端点</summary>
    public static RouteGroupBuilder MapEntityMetaEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/entity-meta")
            .RequirePermission(PermissionCodes.EntityMeta)
            .WithTags("Permission", "EntityMeta");

        group.MapGet("/all", async (EntityMetaAppService entityMetaAppService) =>
        {
            var result = await entityMetaAppService.GetAllAsync();
            return Result<List<EntityMetaVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/table/{tableName}/columns", async (
            string tableName,
            EntityMetaAppService entityMetaAppService) =>
        {
            var result = await entityMetaAppService.GetTableColumnsAsync(tableName);
            return Result<List<EntityMetaVo>>.Success(result).ToApiResult();
        });

        group.MapGet("/table/{tableName}/primary-keys", async (
            string tableName,
            EntityMetaAppService entityMetaAppService) =>
        {
            var result = await entityMetaAppService.GetPrimaryKeysAsync(tableName);
            return Result<List<EntityMetaVo>>.Success(result).ToApiResult();
        });

        return group;
    }
}
