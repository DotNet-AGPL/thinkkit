using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Routing;

namespace Presentation.Endpoints.BI;

/// <summary>BI 模块端点聚合</summary>
public static class BiEndpoints
{
    /// <summary>注册 BI 模块端点</summary>
    public static RouteGroupBuilder MapBiEndpoints(this RouteGroupBuilder api)
    {
        api.MapBiReportEndpoints();

        return api;
    }
}
