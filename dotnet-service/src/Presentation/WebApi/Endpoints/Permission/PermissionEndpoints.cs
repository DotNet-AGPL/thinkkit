using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Routing;

namespace Presentation.Endpoints.Permission;

/// <summary>Permission 模块端点聚合</summary>
public static class PermissionEndpoints
{
    /// <summary>注册 Permission 模块端点</summary>
    public static RouteGroupBuilder MapPermissionEndpoints(this RouteGroupBuilder api)
    {
        api.MapEntityMetaEndpoints();

        return api;
    }
}
