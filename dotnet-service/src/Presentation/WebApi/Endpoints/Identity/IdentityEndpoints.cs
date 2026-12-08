using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Routing;

namespace Presentation.Endpoints.Identity;

/// <summary>Identity 模块端点聚合（不额外增加路由前缀）</summary>
public static class IdentityEndpoints
{
    /// <summary>注册 Identity 模块端点</summary>
    public static RouteGroupBuilder MapIdentityEndpoints(this RouteGroupBuilder api)
    {
        api.MapUserEndpoints();
        api.MapDepartmentEndpoints();
        api.MapMenuEndpoints();
        api.MapRoleEndpoints();
        api.MapRoleMemberEndpoints();
        api.MapRoleMenuEndpoints();

        return api;
    }
}
