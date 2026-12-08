using System.ClientModel.Primitives;
using Application.Ai.Services;

namespace WebApi.Ai;

/// <summary>
/// 外发请求头策略：写会话标识、User-Agent 与配置里的附加头。
/// <para>OpenCode Go 要求每个会话带稳定的 <c>x-opencode-session</c>（缺失直接 400），
/// 并要求客户端使用自己的 User-Agent，否则会被当作通用 SDK 流量。</para>
/// </summary>
public sealed class AiRequestPolicy(
    string? sessionHeader,
    string userAgent,
    IReadOnlyDictionary<string, string>? extraHeaders = null) : PipelinePolicy
{
    /// <inheritdoc />
    public override void Process(PipelineMessage message, IReadOnlyList<PipelinePolicy> pipeline, int currentIndex)
    {
        Apply(message);
        ProcessNext(message, pipeline, currentIndex);
    }

    /// <inheritdoc />
    public override async ValueTask ProcessAsync(PipelineMessage message, IReadOnlyList<PipelinePolicy> pipeline, int currentIndex)
    {
        Apply(message);
        await ProcessNextAsync(message, pipeline, currentIndex);
    }

    private void Apply(PipelineMessage message)
    {
        var headers = message.Request.Headers;

        if (!string.IsNullOrWhiteSpace(userAgent))
            headers.Set("User-Agent", userAgent);

        var session = AiSessionContext.Current;
        if (!string.IsNullOrWhiteSpace(sessionHeader) && !string.IsNullOrWhiteSpace(session))
            headers.Set(sessionHeader, session);

        if (extraHeaders is null)
            return;

        foreach (var pair in extraHeaders)
        {
            if (!string.IsNullOrWhiteSpace(pair.Key))
                headers.Set(pair.Key, pair.Value);
        }
    }
}
