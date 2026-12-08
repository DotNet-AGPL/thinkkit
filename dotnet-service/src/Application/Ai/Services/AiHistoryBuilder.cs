using Microsoft.Extensions.AI;

namespace Application.Ai.Services;

/// <summary>
/// 对话历史拼装：把客户端回传的历史裁剪到安全范围后拼到 system 与当前问题之间。
/// <para>服务端不信任客户端：只接受 user / assistant 两种角色（防止伪造 system 注入），
/// 并按「轮数 + 单条长度 + 总字数」三重上限裁剪，取最近的部分。</para>
/// </summary>
public static class AiHistoryBuilder
{
    /// <summary>角色取值：只允许这两种</summary>
    private const string RoleUser = "user";
    private const string RoleAssistant = "assistant";

    /// <summary>截断后缀</summary>
    private const string Ellipsis = "…";

    /// <summary>构造消息列表：system（+ 上下文记忆）+ 裁剪后的历史 + 当前问题</summary>
    public static List<ChatMessage> Build(
        string systemPrompt,
        string? priorContext,
        string question,
        IReadOnlyList<(string? Role, string? Content)>? history,
        int maxTurns,
        int maxTotalChars,
        int maxMessageChars)
    {
        var messages = new List<ChatMessage> { new(ChatRole.System, systemPrompt) };

        // 上一轮生效的查询条件：紧跟系统提示，且明确标注“可能已过时”，由模型判断是否沿用
        if (!string.IsNullOrWhiteSpace(priorContext))
            messages.Add(new ChatMessage(ChatRole.System, priorContext));

        messages.AddRange(Normalize(history, maxTurns, maxTotalChars, maxMessageChars));
        messages.Add(new ChatMessage(ChatRole.User, question));
        return messages;
    }

    /// <summary>裁剪历史（暴露为独立方法便于单测）</summary>
    public static List<ChatMessage> Normalize(
        IReadOnlyList<(string? Role, string? Content)>? history,
        int maxTurns,
        int maxTotalChars,
        int maxMessageChars)
    {
        var result = new List<ChatMessage>();
        if (history is not { Count: > 0 } || maxTurns <= 0 || maxTotalChars <= 0 || maxMessageChars <= 0)
            return result;

        foreach (var (rawRole, rawContent) in history)
        {
            var role = rawRole?.Trim().ToLowerInvariant();
            if (role is not (RoleUser or RoleAssistant))
                continue;

            var content = rawContent?.Trim();
            if (string.IsNullOrEmpty(content))
                continue;

            if (content.Length > maxMessageChars)
                content = content[..maxMessageChars] + Ellipsis;

            result.Add(new ChatMessage(
                role == RoleAssistant ? ChatRole.Assistant : ChatRole.User,
                content));
        }

        // 只保留最近 maxTurns 轮（一问一答算一轮）
        var take = maxTurns * 2;
        if (result.Count > take)
            result = result.Skip(result.Count - take).ToList();

        // 总字数超限时从最早的消息开始丢
        var total = result.Sum(message => message.Text?.Length ?? 0);
        while (result.Count > 1 && total > maxTotalChars)
        {
            total -= result[0].Text?.Length ?? 0;
            result.RemoveAt(0);
        }

        return result;
    }
}
