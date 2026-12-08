using Application.Auth.Dto;
using Application.Auth.Requests;
using Domain.Common;
using Mediator;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;

namespace Presentation.Endpoints;

/// <summary>认证接口</summary>
public static class AuthEndpoints
{
    /// <summary>注册认证端点</summary>
    public static RouteGroupBuilder MapAuthEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/auth")
            .AllowAnonymous()
            .WithTags("Auth");

        group.MapPost("/login", async (LoginRequest request, IMediator mediator) =>
            {
                var response = await mediator.Send(request);
                return Result<JwtResponse>.Success(response).ToApiResult();
            })
            .WithSummary("用户登录");

        // .NET 10 路由会按 Content-Type 跳过 JSON 端点；低优先级兜底保留 MVC 的 415 语义。
        group.MapPost("/login", () =>
                Result.Error(StatusCodes.Status415UnsupportedMediaType, "Unsupported Media Type")
                    .ToApiResult())
            .WithOrder(1000)
            .ExcludeFromDescription();

        return group;
    }
}
