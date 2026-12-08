using System.Globalization;
using System.Text;
using System.Threading.RateLimiting;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.RateLimiting;

namespace Shared.MemoryGuard;

/// <summary>
/// 内存守卫限流策略：降级态无许可时返回 503，正常态直接放行。
/// </summary>
public sealed class MemoryGuardPolicy : IRateLimiterPolicy<string>
{
    private const int RetryAfterSeconds = 3;

    /// <summary>固定 503 响应体，避免反射式 JSON 序列化，兼容 AOT/裁剪。</summary>
    private static readonly byte[] RejectionBody = Encoding.UTF8.GetBytes(
        """{"code":503,"message":"服务繁忙，请稍后重试","data":null}""");

    private readonly MemoryGuardLimiter _limiter;

    public MemoryGuardPolicy(MemoryGuardLimiter limiter)
    {
        _limiter = limiter;
        OnRejected = HandleRejectedAsync;
    }

    public Func<OnRejectedContext, CancellationToken, ValueTask>? OnRejected { get; }

    public RateLimitPartition<string> GetPartition(HttpContext httpContext)
        => RateLimitPartition.Get("global", _ => _limiter);

    private static async ValueTask HandleRejectedAsync(
        OnRejectedContext context,
        CancellationToken cancellationToken)
    {
        var httpContext = context.HttpContext;

        httpContext.Response.StatusCode = StatusCodes.Status503ServiceUnavailable;
        httpContext.Response.Headers.RetryAfter = RetryAfterSeconds.ToString(CultureInfo.InvariantCulture);
        httpContext.Response.ContentType = "application/json; charset=utf-8";
        httpContext.Response.ContentLength = RejectionBody.Length;

        await httpContext.Response.Body.WriteAsync(RejectionBody, cancellationToken);
    }
}
