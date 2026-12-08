using System.Security.Claims;
using System.Text;
using System.Text.Json;
using System.Text.Json.Serialization;
using System.Threading.Channels;
using Application.Ai.Dto;
using Application.Ai.Services;
using Application.Ai.Vo;
using Domain.Common;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Routing;
using Presentation.Results;
using Shared.Authorization;

namespace Presentation.Endpoints.Ai;

/// <summary>AI 助手接口</summary>
public static class AiEndpoints
{
    /// <summary>注册 AI 助手端点</summary>
    public static RouteGroupBuilder MapAiEndpoints(this RouteGroupBuilder api)
    {
        var group = api.MapGroup("/ai")
            .WithTags("Ai");

        group.MapPost("/chat", async (
            ClaimsPrincipal user,
            AiChatDto.ChatDto request,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var userCode = user.FindFirst("userCode")?.Value ?? string.Empty;
            var result = await aiChatAppService.ChatAsync(userCode, request, cancellationToken);
            return Result<AiChatVo.AnswerVo>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiAssistant);

        // 流式：SSE 推送工具步骤与文本增量（前端 fetch + ReadableStream 消费）
        group.MapPost("/chat/stream", async (
            HttpContext http,
            ClaimsPrincipal user,
            AiChatDto.ChatDto request,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            http.Response.ContentType = "text/event-stream; charset=utf-8";
            http.Response.Headers.CacheControl = "no-cache";
            http.Response.Headers["X-Accel-Buffering"] = "no";

            var userCode = user.FindFirst("userCode")?.Value ?? string.Empty;
            var channel = Channel.CreateUnbounded<AiChatVo.StreamEventVo>(
                new UnboundedChannelOptions { SingleReader = true });

            var running = aiChatAppService.StreamChatAsync(userCode, request, channel.Writer, cancellationToken);

            try
            {
                await foreach (var evt in channel.Reader.ReadAllAsync(cancellationToken))
                {
                    await http.Response.WriteAsync($"data: {JsonSerializer.Serialize(evt, StreamJson)}\n\n", cancellationToken);
                    await http.Response.Body.FlushAsync(cancellationToken);
                }
            }
            catch (Exception) when (cancellationToken.IsCancellationRequested)
            {
                // 客户端主动断开（关页/停止生成）：静默结束，避免冒泡成"未处理异常"
            }

            await running;
        })
            .RequirePermission(PermissionCodes.AiAssistant);

        // 历史会话（仅当前用户，支持关键词与分页）
        group.MapGet("/chat/sessions", async (
            int? page,
            int? size,
            string? keyword,
            ClaimsPrincipal user,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var userCode = user.FindFirst("userCode")?.Value ?? string.Empty;
            var result = await aiChatAppService.GetSessionsAsync(
                userCode, page ?? 1, size ?? 20, keyword, cancellationToken);
            return Result<PageResult<AiChatVo.SessionVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiAssistant);

        // 会话置顶 / 取消置顶
        group.MapPut("/chat/sessions/{sessionId}/pin", async (
            string sessionId,
            AiChatDto.PinDto request,
            ClaimsPrincipal user,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var userCode = user.FindFirst("userCode")?.Value ?? string.Empty;
            await aiChatAppService.PinSessionAsync(userCode, sessionId, request.Pinned, cancellationToken);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiAssistant);

        group.MapGet("/chat/sessions/{sessionId}", async (
            string sessionId,
            ClaimsPrincipal user,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var userCode = user.FindFirst("userCode")?.Value ?? string.Empty;
            var result = await aiChatAppService.GetSessionMessagesAsync(userCode, sessionId, cancellationToken);
            return Result<List<AiChatVo.SessionMessageVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiAssistant);

        // 会话改名（空标题 = 恢复默认首问标题）
        group.MapPut("/chat/sessions/{sessionId}/title", async (
            string sessionId,
            AiChatDto.RenameDto request,
            ClaimsPrincipal user,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var userCode = user.FindFirst("userCode")?.Value ?? string.Empty;
            await aiChatAppService.RenameSessionAsync(userCode, sessionId, request.Title, cancellationToken);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiAssistant);

        // 删除（归档）会话
        group.MapDelete("/chat/sessions/{sessionId}", async (
            string sessionId,
            ClaimsPrincipal user,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var userCode = user.FindFirst("userCode")?.Value ?? string.Empty;
            await aiChatAppService.DeleteSessionAsync(userCode, sessionId, cancellationToken);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiAssistant);

        // ==================== 运维 ====================

        group.MapGet("/logs", async (
            int page,
            int size,
            string? userCode,
            string? status,
            string? errorCode,
            string? keyword,
            DateTime? from,
            DateTime? to,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var result = await aiChatAppService.GetLogsAsync(
                page, size, userCode, status, errorCode, keyword, from, to, cancellationToken);
            return Result<PageResult<AiChatVo.LogVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiOps);

        group.MapGet("/logs/stats", async (
            int? days,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var result = await aiChatAppService.GetLogStatsAsync(days ?? 7, cancellationToken);
            return Result<AiChatVo.LogStatsVo>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiOps);

        // 记录详情
        group.MapGet("/logs/{id:long}", async (
            long id,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var result = await aiChatAppService.GetLogDetailAsync(id, cancellationToken);
            return Result<AiChatVo.LogDetailVo>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiOps);

        // 导出 CSV（按当前筛选，最多 5000 条；UTF-8 BOM 便于 Excel 打开）
        group.MapGet("/logs/export", async (
            string? userCode,
            string? status,
            string? errorCode,
            string? keyword,
            DateTime? from,
            DateTime? to,
            HttpContext http,
            AiChatAppService aiChatAppService,
            CancellationToken cancellationToken) =>
        {
            var rows = await aiChatAppService.GetLogsForExportAsync(
                userCode, status, errorCode, keyword, from, to, cancellationToken);

            var csv = new StringBuilder();
            csv.AppendLine("时间,用户,问题,状态,错误码,模型,通道,会话ID,输入Token,缓存Token,输出Token,耗时ms,首字ms");
            foreach (var row in rows)
            {
                csv.AppendLine(string.Join(',', new[]
                {
                    Csv(row.CreateTime.ToString("yyyy-MM-dd HH:mm:ss")),
                    Csv(row.UserCode),
                    Csv(row.Question),
                    Csv(row.Status),
                    Csv(row.ErrorCode),
                    Csv(row.Model),
                    Csv(row.ProviderCode),
                    Csv(row.SessionId),
                    row.PromptTokens?.ToString() ?? string.Empty,
                    row.CachedTokens?.ToString() ?? string.Empty,
                    row.CompletionTokens?.ToString() ?? string.Empty,
                    row.DurationMs.ToString(),
                    row.FirstTokenMs?.ToString() ?? string.Empty
                }));
            }

            http.Response.ContentType = "text/csv; charset=utf-8";
            http.Response.Headers.ContentDisposition = $"attachment; filename=\"ai-chat-{DateTime.Now:yyyyMMddHHmmss}.csv\"";
            await http.Response.WriteAsync("\uFEFF" + csv, cancellationToken);
        })
            .RequirePermission(PermissionCodes.AiOps);

        group.MapGet("/tools", (AiToolRegistry registry) =>
            Result<List<AiChatVo.ToolVo>>.Success(registry.Describe()).ToApiResult())
            .RequirePermission(PermissionCodes.AiOps);

        // ==================== 模型通道（管理员维护） ====================

        // 通道列表（配置 + 运行态）
        group.MapGet("/providers", async (
            AiProviderAppService aiProviderAppService,
            CancellationToken cancellationToken) =>
        {
            var result = await aiProviderAppService.GetListAsync(cancellationToken);
            return Result<List<AiProviderVo.ProviderVo>>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiProvider);

        // 新增通道
        group.MapPost("/providers", async (
            AiProviderDto.SaveDto request,
            ClaimsPrincipal user,
            AiProviderAppService aiProviderAppService,
            CancellationToken cancellationToken) =>
        {
            var userCode = user.FindFirst("userCode")?.Value;
            var code = await aiProviderAppService.CreateAsync(request, userCode, cancellationToken);
            return Result<string>.Success(code).ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiProvider);

        // 编辑通道
        group.MapPut("/providers/{code}", async (
            string code,
            AiProviderDto.SaveDto request,
            ClaimsPrincipal user,
            AiProviderAppService aiProviderAppService,
            CancellationToken cancellationToken) =>
        {
            var userCode = user.FindFirst("userCode")?.Value;
            await aiProviderAppService.UpdateAsync(code, request, userCode, cancellationToken);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiProvider);

        // 启用 / 停用
        group.MapPut("/providers/{code}/enabled", async (
            string code,
            AiProviderDto.ToggleDto request,
            ClaimsPrincipal user,
            AiProviderAppService aiProviderAppService,
            CancellationToken cancellationToken) =>
        {
            var userCode = user.FindFirst("userCode")?.Value;
            await aiProviderAppService.ToggleAsync(code, request.Enabled, userCode, cancellationToken);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiProvider);

        // 连通性测试
        group.MapPost("/providers/{code}/test", async (
            string code,
            AiProviderAppService aiProviderAppService,
            CancellationToken cancellationToken) =>
        {
            var result = await aiProviderAppService.TestAsync(code, cancellationToken);
            return Result<AiProviderVo.TestVo>.Success(result).ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiProvider);

        // 手动刷新缓存
        group.MapPost("/providers/reload", async (
            AiProviderAppService aiProviderAppService,
            CancellationToken cancellationToken) =>
        {
            await aiProviderAppService.ReloadAsync(cancellationToken);
            return Result.Success().ToApiResult();
        })
            .RequirePermission(PermissionCodes.AiProvider);

        return group;
    }

    /// <summary>SSE 事件序列化选项（camelCase，省略 null 字段以减少传输量）</summary>
    private static readonly JsonSerializerOptions StreamJson = new(JsonSerializerDefaults.Web)
    {
        DefaultIgnoreCondition = JsonIgnoreCondition.WhenWritingNull
    };

    /// <summary>CSV 字段转义</summary>
    private static string Csv(string? value)
    {
        if (string.IsNullOrEmpty(value))
            return string.Empty;

        var text = value.Replace("\r", " ").Replace("\n", " ");
        return text.Contains(',') || text.Contains('"')
            ? $"\"{text.Replace("\"", "\"\"")}\""
            : text;
    }
}
