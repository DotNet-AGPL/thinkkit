using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Routing;

namespace Presentation.Endpoints.Audit;

/// <summary>Audit 模块端点聚合</summary>
public static class AuditEndpoints
{
    /// <summary>注册 Audit 模块端点</summary>
    public static RouteGroupBuilder MapAuditEndpoints(this RouteGroupBuilder api)
    {
        api.MapOperationLogEndpoints();
        api.MapOperationConfigEndpoints();
        api.MapOnlineUserEndpoints();
        api.MapLoginHistoryEndpoints();

        return api;
    }
}
