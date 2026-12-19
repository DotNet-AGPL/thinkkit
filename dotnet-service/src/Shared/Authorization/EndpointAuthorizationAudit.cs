using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Microsoft.AspNetCore.Authorization;

namespace Shared.Authorization;

/// <summary>
/// 启动期兜底审计：所有 <c>/api</c> 端点必须显式声明访问规则，
/// 否则拒绝启动（fail-closed），防止以后新增端点忘记加权限。
/// </summary>
public static class EndpointAuthorizationAudit
{
    /// <summary>校验端点声明完整性，返回已审计的 /api 端点数量</summary>
    public static int Verify(IEndpointRouteBuilder app) => Verify(app.DataSources);

    /// <summary>校验端点声明完整性（供集成测试直接传入数据源），返回已审计的 /api 端点数量</summary>
    public static int Verify(IEnumerable<EndpointDataSource> dataSources)
    {
        var missing = new List<string>();
        var audited = 0;

        foreach (var endpoint in dataSources.SelectMany(source => source.Endpoints))
        {
            if (endpoint is not RouteEndpoint route)
                continue;

            var pattern = "/" + (route.RoutePattern.RawText ?? string.Empty).TrimStart('/');
            if (!pattern.StartsWith("/api", StringComparison.OrdinalIgnoreCase))
                continue;

            audited++;

            if (endpoint.Metadata.GetMetadata<AllowAnonymousAttribute>() is not null)
                continue;

            if (endpoint.Metadata.GetOrderedMetadata<IEndpointAccessRule>().Count > 0)
                continue;

            missing.Add($"{pattern}  ({string.Join(",", route.Metadata.GetMetadata<HttpMethodMetadata>()?.HttpMethods ?? [])})");
        }

        if (missing.Count == 0)
            return audited;

        throw new InvalidOperationException(
            "以下 /api 端点未声明访问规则，请补充 RequirePermission / AllowAnyAuthenticated / AllowAnonymous：" +
            Environment.NewLine + string.Join(Environment.NewLine, missing.OrderBy(m => m, StringComparer.Ordinal)));
    }
}
