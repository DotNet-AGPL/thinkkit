using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Routing;
using Presentation.Endpoints.Ai;
using Presentation.Endpoints.Audit;
using Presentation.Endpoints.BI;
using Presentation.Endpoints.Data;
using Presentation.Endpoints.Identity;
using Presentation.Endpoints.Notice;
using Presentation.Endpoints.Permission;
using Presentation.Endpoints.Storage;
using Shared.MemoryGuard;

namespace Presentation.Endpoints;

/// <summary>API 端点注册入口</summary>
public static class ApiEndpoints
{
    /// <summary>注册全部 Minimal API 端点</summary>
    public static IEndpointRouteBuilder MapApiEndpoints(this IEndpointRouteBuilder app)
    {
        var api = app.MapGroup("/api");

        // Enabled 在启动时读取；关闭时不挂载端点策略。
        // 修改配置后需重启程序生效。
        api.RequireMemoryGuard();

        api.MapPublicEndpoints();
        api.MapAuthEndpoints();
        api.MapSystemEndpoints();
        api.MapIdentityEndpoints();
        api.MapStorageEndpoints();
        api.MapAuditEndpoints();
        api.MapNoticeEndpoints();
        api.MapPermissionEndpoints();
        api.MapBiEndpoints();
        api.MapDataEndpoints();
        api.MapAiEndpoints();

        return app;
    }
}
