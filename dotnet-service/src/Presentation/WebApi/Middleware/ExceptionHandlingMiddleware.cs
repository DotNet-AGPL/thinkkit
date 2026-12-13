using System.Text.Json;
using Domain.Common;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Http.Json;
using Microsoft.Extensions.Options;

namespace Presentation.Middleware;

/// <summary>全局异常处理中间件</summary>
public class ExceptionHandlingMiddleware
{
    private readonly RequestDelegate _next;
    private readonly ILogger<ExceptionHandlingMiddleware> _logger;
    private readonly JsonSerializerOptions _jsonOptions;

    public ExceptionHandlingMiddleware(
        RequestDelegate next,
        ILogger<ExceptionHandlingMiddleware> logger,
        IOptions<JsonOptions> jsonOptions)
    {
        _next = next;
        _logger = logger;
        // 复用全局 JSON 配置（camelCase / 自定义转换器），避免每次异常新建 options
        _jsonOptions = jsonOptions.Value.SerializerOptions;
    }

    public async Task InvokeAsync(HttpContext context)
    {
        try
        {
            await _next(context);
        }
        catch (BusinessException ex)
        {
            LogBusinessException(context, ex);
            await HandleExceptionAsync(context, ex);
        }
        catch (BadHttpRequestException ex)
        {
            // 客户端构造的非法请求：只记一行，不输出堆栈；属客户端噪音，不占用生产 Warning 通道
            _logger.LogInformation("非法请求 {Code}: {Message} {Method} {Path}",
                ex.StatusCode, ex.Message, context.Request.Method, context.Request.Path);
            await HandleExceptionAsync(context, ex);
        }
        catch (Exception ex)
        {
            _logger.LogError(ex, "未处理异常 {Method} {Path}", context.Request.Method, context.Request.Path);
            await HandleExceptionAsync(context, ex);
        }
    }

    /// <summary>
    /// 业务异常按状态码分级记录：5xx 记 Error（含堆栈），4xx 只记一行；401 属高频鉴权失败，降到 Debug
    /// </summary>
    private void LogBusinessException(HttpContext context, BusinessException ex)
    {
        if (ex.Code >= StatusCodes.Status500InternalServerError)
        {
            _logger.LogError(ex, "业务处理失败 {Code}: {Message} {Method} {Path}",
                ex.Code, ex.Message, context.Request.Method, context.Request.Path);
        }
        else if (ex.Code == StatusCodes.Status401Unauthorized)
        {
            // 登录失败等预期业务结果，压测/暴力破解场景下量极大，不写堆栈也不占用 Information 通道
            _logger.LogDebug("鉴权失败 {Code}: {Message} {Method} {Path}",
                ex.Code, ex.Message, context.Request.Method, context.Request.Path);
        }
        else
        {
            _logger.LogInformation("业务请求被拒绝 {Code}: {Message} {Method} {Path}",
                ex.Code, ex.Message, context.Request.Method, context.Request.Path);
        }
    }

    private async Task HandleExceptionAsync(HttpContext context, Exception exception)
    {
        var result = exception switch
        {
            BusinessException businessEx => new Result
            {
                Code = businessEx.Code,
                Message = businessEx.Message,
                Data = null
            },
            BadHttpRequestException badRequestEx => new Result
            {
                Code = badRequestEx.StatusCode,
                Message = badRequestEx.Message,
                Data = null
            },
            _ => new Result
            {
                Code = StatusCodes.Status500InternalServerError,
                Message = exception.Message,
                Data = null
            }
        };

        // 响应已开始写出（如流式下载中途失败）时无法再改写状态码/响应体，避免二次异常
        if (context.Response.HasStarted)
            return;

        context.Response.ContentType = "application/json";
        context.Response.StatusCode = result.Code;

        await context.Response.WriteAsync(JsonSerializer.Serialize(result, _jsonOptions));
    }
}
