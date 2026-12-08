using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Routing;

namespace Presentation.Endpoints.Storage;

/// <summary>Storage 模块端点聚合</summary>
public static class StorageEndpoints
{
    /// <summary>注册 Storage 模块端点</summary>
    public static RouteGroupBuilder MapStorageEndpoints(this RouteGroupBuilder api)
    {
        api.MapSysFileEndpoints();
        api.MapPersonalFileEndpoints();
        api.MapBusinessFileEndpoints();

        return api;
    }
}
