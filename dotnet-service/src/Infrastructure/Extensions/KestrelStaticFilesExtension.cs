using System.Text;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.Extensions.FileProviders;

namespace Infrastructure.Extensions;

public static class KestrelStaticFilesExtension
{
    private static string[] defaultPhysicalDir = ["wwwroot", "static"];

    public static WebApplication UseStaticVue(this WebApplication app, string[]? physicalDir = default, string requestPath = "/static")
    {
        // 前端托管：/static（SPA）与 /files（上传文件直出），目录与启动文件同目录
        app.UseMiddleware<AppConfigInjectVueMiddleware>(requestPath);

        var staticRoot = Path.Combine([AppContext.BaseDirectory, .. (physicalDir ?? defaultPhysicalDir)]);
        Directory.CreateDirectory(staticRoot);

        var indexHtmlPath = Path.Combine(staticRoot, "index.html");

        app.UseStaticFiles(new StaticFileOptions
        {
            FileProvider = new PhysicalFileProvider(staticRoot),
            //RequestPath = "/static",
            RequestPath = requestPath,
            OnPrepareResponse = ctx =>
            {
                ctx.Context.Response.Headers.CacheControl = ctx.File.Name.EndsWith(".html", StringComparison.OrdinalIgnoreCase)
                    ? "no-cache, no-store, must-revalidate"
                    : "public, max-age=600";
            }
        });

        // SPA 深链接回退：/static 下未命中静态文件（无扩展名）→ index.html（注入由 AppConfigInjectMiddleware 完成）
        app.Use(async (context, next) =>
        {
            if (HttpMethods.IsGet(context.Request.Method)
                && !Path.HasExtension(context.Request.Path)
                && context.Request.Path.StartsWithSegments("/static")
                && File.Exists(indexHtmlPath))
            {
                context.Response.ContentType = "text/html; charset=utf-8";
                await context.Response.WriteAsync(await File.ReadAllTextAsync(indexHtmlPath));
                return;
            }

            await next(context);
        });

        return app;
    }

    public static WebApplication UseStaticStorage(this WebApplication app, string physicalRoot, string requestPath = "/files")
    {
        if (string.IsNullOrEmpty(physicalRoot))
        {
            return app;
        }

        Directory.CreateDirectory(physicalRoot);

        app.UseStaticFiles(new StaticFileOptions
        {
            FileProvider = new PhysicalFileProvider(physicalRoot),
            //RequestPath = "/files"
            RequestPath = requestPath
        });

        return app;
    }

    /// <summary>
    /// 前端托管配置注入Vue中间件（复刻 Java AppConfigInjectFilter）。
    /// 仅处理 /static 下 HTML 形响应，注入 &lt;base&gt; 与 window.__APP_CONFIG__。
    /// </summary>
    private class AppConfigInjectVueMiddleware
    {
        private readonly RequestDelegate _next;

        private readonly string _requestPath;

        public AppConfigInjectVueMiddleware(RequestDelegate next, string requestPath)
        {
            _next = next;
            _requestPath = requestPath;
        }

        public async Task InvokeAsync(HttpContext context)
        {
            if (!ShouldProcess(context, _requestPath))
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
                    var injected = InjectPathBase(html, context.Request.PathBase);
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

        /// <summary>
        /// 仅处理 GET 且路径位于 /static 下、形如 HTML 的请求（避免缓冲 JS/CSS）
        /// </summary>
        private static bool ShouldProcess(HttpContext context, string requestPath = "/static")
        {
            if (!HttpMethods.IsGet(context.Request.Method))
            {
                return false;
            }

            if (!context.Request.Path.StartsWithSegments(requestPath, out var remaining))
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

        private static string InjectPathBase(string html, PathString pathBase)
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
}
