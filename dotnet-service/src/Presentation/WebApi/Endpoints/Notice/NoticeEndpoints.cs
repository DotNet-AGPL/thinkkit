using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Routing;

namespace Presentation.Endpoints.Notice;

/// <summary>Notice 模块端点聚合</summary>
public static class NoticeEndpoints
{
    /// <summary>注册 Notice 模块端点</summary>
    public static RouteGroupBuilder MapNoticeEndpoints(this RouteGroupBuilder api)
    {
        api.MapNoticeManageEndpoints();
        api.MapNoticePortalEndpoints();

        return api;
    }
}
