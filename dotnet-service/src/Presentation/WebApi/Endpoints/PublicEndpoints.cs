using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.RateLimiting;
using Microsoft.AspNetCore.Routing;
using Presentation.Models;
using Presentation.Results;

namespace Presentation.Endpoints;

/// <summary>公共接口</summary>
public static class PublicEndpoints
{
    /// <summary>注册公共接口端点</summary>
    public static RouteGroupBuilder MapPublicEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/public")
            .AllowAnonymous()
            .WithTags("Public");

        group.MapGet("/health", () => Result<PublicHealthVo>.Success(new PublicHealthVo
        {
            Status = "ok",
            Timestamp = DateTime.Now
        }).ToApiResult())
            .DisableRateLimiting();

        group.MapGet("/info", () => Result<PublicInfoVo>.Success(new PublicInfoVo
        {
            AppName = "ThinkKit",
            Version = "1.0.0",
            Environment = Environment.GetEnvironmentVariable("ASPNETCORE_ENVIRONMENT") ?? "Production"
        }).ToApiResult());

        return group;
    }
}
