using System.Text;

namespace Presentation.Middleware;

/// <summary>
/// 前端托管配置注入中间件（复刻 Java AppConfigInjectFilter）。
/// 仅处理 /static 下 HTML 形响应，注入 &lt;base&gt; 与 window.__APP_CONFIG__。
/// </summary>
public class AppConfigInjectMiddleware
{
    private readonly RequestDelegate _next;

    public AppConfigInjectMiddleware(RequestDelegate next)
    {
        _next = next;
    }

    public async Task InvokeAsync(HttpContext context)
    {
        if (!ShouldProcess(context))
        {
            await _next(context);
            return;
        }

        var originalBody = context.Response.Body;
        using var buffer = new MemoryStream();
        context.Response.Body = buffer;

        try
        {
            await _next(context);
            buffer.Position = 0;

            var contentType = context.Response.ContentType ?? string.Empty;
            if (context.Response.StatusCode == StatusCodes.Status200OK &&
                contentType.Contains("text/html", StringComparison.OrdinalIgnoreCase))
            {
                using var reader = new StreamReader(buffer, Encoding.UTF8, detectEncodingFromByteOrderMarks: true, leaveOpen: true);
                var html = await reader.ReadToEndAsync();
                var injected = Inject(html, context.Request.PathBase);
                var bytes = Encoding.UTF8.GetBytes(injected);

                context.Response.Body = originalBody;
                context.Response.ContentLength = bytes.Length;
                await originalBody.WriteAsync(bytes);
            }
            else
            {
                context.Response.Body = originalBody;
                await buffer.CopyToAsync(originalBody);
            }
        }
        finally
        {
            context.Response.Body = originalBody;
        }
    }

    /// <summary>仅处理 GET 且路径位于 /static 下、形如 HTML 的请求（避免缓冲 JS/CSS）</summary>
    private static bool ShouldProcess(HttpContext context)
    {
        if (!HttpMethods.IsGet(context.Request.Method))
        {
            return false;
        }

        if (!context.Request.Path.StartsWithSegments("/static", out var remaining))
        {
            return false;
        }

        var path = remaining.Value ?? string.Empty;
        if (path.Length == 0 || path.EndsWith('/'))
        {
            return true;
        }

        if (path.EndsWith(".html", StringComparison.OrdinalIgnoreCase))
        {
            return true;
        }

        return !Path.HasExtension(path);
    }

    private static string Inject(string html, PathString pathBase)
    {
        var prefix = pathBase.HasValue ? pathBase.Value!.TrimEnd('/') : string.Empty;
        var baseTag = $"<base href=\"{prefix}/static/\">";
        var configJson = $"{{\"pathBase\":\"{prefix}/\",\"apiBase\":\"{prefix}/api\",\"appBase\":\"{prefix}/static/\"}}";
        var script = $"<script>window.__APP_CONFIG__={configJson}</script>";

        return html
            .Replace("<head>", "<head>" + baseTag, StringComparison.OrdinalIgnoreCase)
            .Replace("</head>", script + "</head>", StringComparison.OrdinalIgnoreCase);
    }
}