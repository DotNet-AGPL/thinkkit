using System.ClientModel;
using System.ClientModel.Primitives;
using Application.Ai.Caching;
using Application.Ai.Options;
using Microsoft.Extensions.AI;
using OpenAI;
using OpenAI.Chat;

namespace WebApi.Ai;

/// <summary>
/// 按通道配置构造 OpenAI 兼容客户端（每次新建，实例由 <c>AiProviderPool</c> 缓存复用）。
/// </summary>
public sealed class AiChatClientFactory : IAiChatClientFactory
{
    /// <inheritdoc />
    public IChatClient Create(AiProviderSnapshot provider)
    {
        if (!provider.IsReady)
            throw new InvalidOperationException($"AI 通道配置不完整：{provider.Code}");

        

        var clientOptions = new OpenAIClientOptions { Endpoint = new Uri(provider.BaseUrl!) };

        // 会话标识 + 自有 User-Agent：OpenCode Go 缺 x-opencode-session 直接 400，
        // 且要求客户端标识自己（DeepSeek 官方不需要，多发送无副作用）
        clientOptions.AddPolicy(
            new AiRequestPolicy(
                provider.SessionHeader,
                AiConstants.UserAgent,
                ParseHeaders(provider.ExtraHeaders)),
            PipelinePosition.PerCall);

        var openAi = new OpenAIClient(new ApiKeyCredential(provider.ApiKey!), clientOptions);
        return openAi.GetChatClient(provider.Model!).AsIChatClient();
    }

    /// <summary>解析附加请求头（非法 JSON 静默忽略，避免一条配置写错导致整个通道不可用）</summary>
    private static Dictionary<string, string> ParseHeaders(string? json)
    {
        var result = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        if (string.IsNullOrWhiteSpace(json))
            return result;

        try
        {
            using var document = System.Text.Json.JsonDocument.Parse(json);
            if (document.RootElement.ValueKind != System.Text.Json.JsonValueKind.Object)
                return result;

            foreach (var property in document.RootElement.EnumerateObject())
            {
                if (property.Value.ValueKind == System.Text.Json.JsonValueKind.String)
                    result[property.Name] = property.Value.GetString() ?? string.Empty;
            }
        }
        catch (System.Text.Json.JsonException)
        {
            // 忽略
        }

        return result;
    }
}
